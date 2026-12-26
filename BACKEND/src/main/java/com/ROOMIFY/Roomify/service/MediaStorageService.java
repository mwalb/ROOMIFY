package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.model.MediaAsset;
import com.ROOMIFY.Roomify.repository.MediaAssetRepository;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class MediaStorageService {

    private static final Logger log = LoggerFactory.getLogger(MediaStorageService.class);
    private static final DateTimeFormatter AMZ_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter DATE_STAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public record StoredMedia(MediaAsset metadata, byte[] bytes, String contentType) {}

    @Autowired
    private MediaAssetRepository repository;

    @Value("${file.upload.dir:uploads}")
    private String uploadDir;

    @Value("${media.storage.s3.enabled:false}")
    private boolean s3Enabled;

    @Value("${media.storage.s3.bucket:}")
    private String s3Bucket;

    @Value("${media.storage.s3.region:auto}")
    private String s3Region;

    @Value("${media.storage.s3.endpoint:}")
    private String s3Endpoint;

    @Value("${media.storage.s3.access-key:}")
    private String s3AccessKey;

    @Value("${media.storage.s3.secret-key:}")
    private String s3SecretKey;

    @Value("${media.storage.db-fallback.enabled:true}")
    private boolean dbFallbackEnabled;

    @Value("${media.storage.db-fallback.max-bytes:20971520}")
    private long dbFallbackMaxBytes;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build();

    public Path getUploadBasePath() {
        Path path = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(path) && Files.exists(Paths.get("BACKEND", uploadDir))) {
            return Paths.get("BACKEND", uploadDir).toAbsolutePath().normalize();
        }
        return path;
    }

    /**
     * Persists media bytes to S3-compatible object storage (when enabled),
     * or to PostgreSQL (DB fallback, surviving ephemeral Fly.io restarts and multi-machine routing)
     * plus local disk cache.
     */
    @Transactional
    public String storeMedia(String urlPath, String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return normalizeUrlPath(urlPath);
        }
        String normalizedPath = normalizeUrlPath(urlPath);
        String resolvedContentType = resolveContentType(normalizedPath, contentType);
        String storageKey = toRelativeKey(normalizedPath);

        if (isS3Configured()) {
            putObjectToS3(storageKey, resolvedContentType, bytes);
            saveMetadata(normalizedPath, resolvedContentType, bytes.length, "S3", storageKey, null);
        } else if (shouldStoreInDatabase(bytes.length)) {
            writeToVolumeBestEffort(storageKey, bytes);
            saveMetadata(normalizedPath, resolvedContentType, bytes.length, "DATABASE", storageKey, bytes);
        } else {
            writeToVolume(storageKey, bytes);
            saveMetadata(normalizedPath, resolvedContentType, bytes.length, "VOLUME", storageKey, null);
        }

        return normalizedPath;
    }

    /**
     * Streams an uploaded file to S3 (when enabled) or local disk, and persists bytes in PostgreSQL
     * when DB fallback is enabled and the file size is within the configured limit.
     */
    @Transactional
    public String storeMediaStream(String urlPath, String contentType, InputStream inputStream) {
        if (inputStream == null) {
            return normalizeUrlPath(urlPath);
        }
        String normalizedPath = normalizeUrlPath(urlPath);
        String resolvedContentType = resolveContentType(normalizedPath, contentType);
        String storageKey = toRelativeKey(normalizedPath);

        try {
            if (isS3Configured()) {
                Path tempFile = Files.createTempFile("roomify-upload-", ".tmp");
                try {
                    Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
                    byte[] bytes = Files.readAllBytes(tempFile);
                    putObjectToS3(storageKey, resolvedContentType, bytes);
                    saveMetadata(normalizedPath, resolvedContentType, bytes.length, "S3", storageKey, null);
                } finally {
                    Files.deleteIfExists(tempFile);
                }
            } else {
                Path diskPath = resolveSafeDiskPath(storageKey);
                if (diskPath.getParent() != null && !Files.exists(diskPath.getParent())) {
                    Files.createDirectories(diskPath.getParent());
                }
                long written = Files.copy(inputStream, diskPath, StandardCopyOption.REPLACE_EXISTING);
                if (shouldStoreInDatabase(written)) {
                    byte[] bytes = Files.readAllBytes(diskPath);
                    saveMetadata(normalizedPath, resolvedContentType, written, "DATABASE", storageKey, bytes);
                } else {
                    saveMetadata(normalizedPath, resolvedContentType, written, "VOLUME", storageKey, null);
                }
            }
        } catch (IOException e) {
            log.error("Failed to store media stream for path={}: {}", normalizedPath, e.getMessage(), e);
            throw new IllegalStateException("Failed to persist uploaded media", e);
        }

        return normalizedPath;
    }

    @Transactional(readOnly = true)
    public Optional<StoredMedia> findMedia(String urlPath) {
        String normalizedPath;
        try {
            normalizedPath = normalizeUrlPath(urlPath);
        } catch (IllegalArgumentException e) {
            log.warn("Rejected unsafe media lookup path: {}", e.getMessage());
            return Optional.empty();
        }
        String storageKey = toRelativeKey(normalizedPath);

        // 1. Fast path: local disk cache (avoids DB/S3 round-trip when already present on this machine)
        try {
            Path diskPath = resolveSafeDiskPath(storageKey);
            if (Files.exists(diskPath) && Files.isRegularFile(diskPath)) {
                byte[] bytes = Files.readAllBytes(diskPath);
                if (bytes.length > 0) {
                    String detectedType = resolveContentType(normalizedPath, Files.probeContentType(diskPath));
                    MediaAsset meta = new MediaAsset(normalizedPath, detectedType, (long) bytes.length, "VOLUME", storageKey);
                    return Optional.of(new StoredMedia(meta, bytes, detectedType));
                }
            }
        } catch (IOException e) {
            log.warn("Failed reading media from local cache for path={}: {}", normalizedPath, e.getMessage());
        }

        // 2. Durable path: PostgreSQL metadata + S3 or PostgreSQL BYTEA fallback
        Optional<MediaAsset> dbMeta = repository.findByPath(normalizedPath);
        if (dbMeta.isPresent()) {
            MediaAsset meta = dbMeta.get();
            if ("S3".equalsIgnoreCase(meta.getStorageProvider()) && isS3Configured()) {
                Optional<byte[]> s3Bytes = getObjectFromS3(meta.getStorageKey());
                if (s3Bytes.isPresent()) {
                    writeToVolumeBestEffort(storageKey, s3Bytes.get());
                    return Optional.of(new StoredMedia(meta, s3Bytes.get(),
                            resolveContentType(normalizedPath, meta.getContentType())));
                }
            }
            byte[] dbBytes = meta.getData();
            if (dbBytes != null && dbBytes.length > 0) {
                writeToVolumeBestEffort(storageKey, dbBytes);
                return Optional.of(new StoredMedia(meta, dbBytes,
                        resolveContentType(normalizedPath, meta.getContentType())));
            }
        }

        // 3. Direct S3 fallback if metadata row is absent
        if (isS3Configured() && dbMeta.isEmpty()) {
            Optional<byte[]> s3Bytes = getObjectFromS3(storageKey);
            if (s3Bytes.isPresent()) {
                byte[] bytes = s3Bytes.get();
                writeToVolumeBestEffort(storageKey, bytes);
                String detectedType = resolveContentType(normalizedPath, null);
                MediaAsset meta = new MediaAsset(normalizedPath, detectedType, (long) bytes.length, "S3", storageKey);
                return Optional.of(new StoredMedia(meta, bytes, detectedType));
            }
        }

        return Optional.empty();
    }

    private boolean shouldStoreInDatabase(long sizeBytes) {
        return dbFallbackEnabled && sizeBytes > 0 && sizeBytes <= dbFallbackMaxBytes;
    }

    private void saveMetadata(String normalizedPath, String contentType, long sizeBytes, String provider, String storageKey, byte[] data) {
        MediaAsset asset = repository.findByPath(normalizedPath).orElseGet(MediaAsset::new);
        asset.setPath(normalizedPath);
        asset.setContentType(contentType);
        asset.setFileSize(sizeBytes);
        asset.setStorageProvider(provider);
        asset.setStorageKey(storageKey);
        asset.setData(data);
        repository.save(asset);
    }

    private void writeToVolumeBestEffort(String storageKey, byte[] bytes) {
        try {
            writeToVolume(storageKey, bytes);
        } catch (Exception e) {
            log.warn("Local disk cache write skipped for key={}: {}", storageKey, e.getMessage());
        }
    }

    private void writeToVolume(String storageKey, byte[] bytes) {
        try {
            Path diskPath = resolveSafeDiskPath(storageKey);
            if (diskPath.getParent() != null && !Files.exists(diskPath.getParent())) {
                Files.createDirectories(diskPath.getParent());
            }
            Files.write(diskPath, bytes);
        } catch (IOException e) {
            log.error("Failed writing media to volume key={}: {}", storageKey, e.getMessage(), e);
            throw new IllegalStateException("Failed to write media to persistent volume", e);
        }
    }

    private Path resolveSafeDiskPath(String storageKey) {
        Path base = getUploadBasePath();
        Path resolved = base.resolve(storageKey).normalize();
        if (!resolved.startsWith(base)) {
            throw new IllegalArgumentException("Path traversal detected for storage key");
        }
        return resolved;
    }

    private String normalizeUrlPath(String urlPath) {
        if (urlPath == null || urlPath.isBlank()) {
            throw new IllegalArgumentException("Media path must not be blank");
        }
        String normalized = urlPath.trim().replace("\\", "/");
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.contains("..")) {
            throw new IllegalArgumentException("Invalid relative path segments");
        }
        return normalized;
    }

    private String toRelativeKey(String normalizedPath) {
        if (normalizedPath.startsWith("/uploads/")) {
            return normalizedPath.substring("/uploads/".length());
        }
        return normalizedPath.startsWith("/") ? normalizedPath.substring(1) : normalizedPath;
    }

    private boolean isS3Configured() {
        return s3Enabled
                && s3Bucket != null && !s3Bucket.isBlank()
                && s3AccessKey != null && !s3AccessKey.isBlank()
                && s3SecretKey != null && !s3SecretKey.isBlank();
    }

    private void putObjectToS3(String objectKey, String contentType, byte[] bytes) {
        try {
            URI endpointUri = resolveObjectUri(objectKey);
            ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
            String amzDate = AMZ_DATE_FMT.format(now);
            String dateStamp = DATE_STAMP_FMT.format(now);
            String payloadHash = sha256Hex(bytes);
            String host = endpointUri.getHost() + (endpointUri.getPort() > 0 ? ":" + endpointUri.getPort() : "");

            String canonicalHeaders = "host:" + host + "\n"
                    + "x-amz-content-sha256:" + payloadHash + "\n"
                    + "x-amz-date:" + amzDate + "\n";
            String signedHeaders = "host;x-amz-content-sha256;x-amz-date";

            String canonicalRequest = "PUT\n"
                    + endpointUri.getRawPath() + "\n"
                    + "\n"
                    + canonicalHeaders + "\n"
                    + signedHeaders + "\n"
                    + payloadHash;

            String authorization = buildSigV4Authorization(amzDate, dateStamp, signedHeaders, canonicalRequest);
            RequestBody body = RequestBody.create(bytes, MediaType.parse(contentType));
            Request request = new Request.Builder()
                    .url(endpointUri.toString())
                    .put(body)
                    .addHeader("Host", host)
                    .addHeader("x-amz-date", amzDate)
                    .addHeader("x-amz-content-sha256", payloadHash)
                    .addHeader("Authorization", authorization)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    throw new IllegalStateException("S3 PUT failed with HTTP " + response.code());
                }
            }
        } catch (Exception e) {
            log.error("Failed uploading media object key={} to S3: {}", objectKey, e.getMessage(), e);
            throw new IllegalStateException("Failed to upload media to object storage", e);
        }
    }

    private Optional<byte[]> getObjectFromS3(String objectKey) {
        try {
            URI endpointUri = resolveObjectUri(objectKey);
            ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
            String amzDate = AMZ_DATE_FMT.format(now);
            String dateStamp = DATE_STAMP_FMT.format(now);
            String payloadHash = sha256Hex(new byte[0]);
            String host = endpointUri.getHost() + (endpointUri.getPort() > 0 ? ":" + endpointUri.getPort() : "");

            String canonicalHeaders = "host:" + host + "\n"
                    + "x-amz-content-sha256:" + payloadHash + "\n"
                    + "x-amz-date:" + amzDate + "\n";
            String signedHeaders = "host;x-amz-content-sha256;x-amz-date";

            String canonicalRequest = "GET\n"
                    + endpointUri.getRawPath() + "\n"
                    + "\n"
                    + canonicalHeaders + "\n"
                    + signedHeaders + "\n"
                    + payloadHash;

            String authorization = buildSigV4Authorization(amzDate, dateStamp, signedHeaders, canonicalRequest);
            Request request = new Request.Builder()
                    .url(endpointUri.toString())
                    .get()
                    .addHeader("Host", host)
                    .addHeader("x-amz-date", amzDate)
                    .addHeader("x-amz-content-sha256", payloadHash)
                    .addHeader("Authorization", authorization)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    if (response.code() != 404) {
                        log.warn("S3 GET failed for key={} with HTTP {}", objectKey, response.code());
                    }
                    return Optional.empty();
                }
                return Optional.of(response.body().bytes());
            }
        } catch (Exception e) {
            log.warn("Failed fetching media object key={} from S3: {}", objectKey, e.getMessage());
            return Optional.empty();
        }
    }

    private URI resolveObjectUri(String objectKey) {
        String cleanKey = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        String baseEndpoint = (s3Endpoint != null && !s3Endpoint.isBlank())
                ? s3Endpoint.trim().replaceAll("/+$", "")
                : "https://s3." + s3Region + ".amazonaws.com";
        return URI.create(baseEndpoint + "/" + s3Bucket.trim() + "/" + cleanKey);
    }

    private String buildSigV4Authorization(String amzDate, String dateStamp, String signedHeaders, String canonicalRequest)
            throws Exception {
        String region = (s3Region != null && !s3Region.isBlank()) ? s3Region.trim() : "us-east-1";
        String scope = dateStamp + "/" + region + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n"
                + amzDate + "\n"
                + scope + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));

        byte[] kDate = hmacSha256(("AWS4" + s3SecretKey).getBytes(StandardCharsets.UTF_8), dateStamp);
        byte[] kRegion = hmacSha256(kDate, region);
        byte[] kService = hmacSha256(kRegion, "s3");
        byte[] kSigning = hmacSha256(kService, "aws4_request");
        String signature = toHex(hmacSha256(kSigning, stringToSign));

        return "AWS4-HMAC-SHA256 Credential=" + s3AccessKey.trim() + "/" + scope
                + ", SignedHeaders=" + signedHeaders
                + ", Signature=" + signature;
    }

    private static byte[] hmacSha256(byte[] key, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256Hex(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return toHex(digest.digest(bytes));
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b));
        }
        return sb.toString();
    }

    public static String resolveContentType(String path, String providedType) {
        if (providedType != null && !providedType.isBlank() && !providedType.equals("application/octet-stream")) {
            return providedType;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".webm")) return "video/webm";
        if (lower.endsWith(".mov")) return "video/quicktime";
        if (lower.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }
}
