package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.model.PromoCampaign;
import com.ROOMIFY.Roomify.repository.PromoCampaignRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.MonthDay;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class PromoCampaignService {

    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Africa/Dar_es_Salaam");

    @Autowired
    private PromoCampaignRepository promoCampaignRepository;

    public List<PromoCampaign> getActiveCampaigns(String placement) {
        return getActiveCampaigns(placement, LocalDateTime.now(DEFAULT_ZONE));
    }

    public List<PromoCampaign> getActiveCampaigns(String placement, LocalDateTime now) {
        return promoCampaignRepository.findByActiveTrueOrderByPriorityDescIdDesc()
                .stream()
                .filter(c -> matchesPlacement(c, placement))
                .filter(c -> isCampaignActive(c, now))
                .toList();
    }

    public List<PromoCampaign> getAllCampaigns() {
        return promoCampaignRepository.findAllByOrderByPriorityDescIdDesc();
    }

    public Optional<PromoCampaign> findById(Long id) {
        return promoCampaignRepository.findById(id);
    }

    public PromoCampaign save(PromoCampaign campaign) {
        return promoCampaignRepository.save(campaign);
    }

    public void deleteById(Long id) {
        promoCampaignRepository.deleteById(id);
    }

    public boolean trackEvent(Long id, String eventType) {
        Optional<PromoCampaign> opt = promoCampaignRepository.findById(id);
        if (opt.isEmpty()) {
            return false;
        }
        PromoCampaign campaign = opt.get();
        String normalized = eventType == null ? "" : eventType.trim().toLowerCase(Locale.ROOT);
        if ("click".equals(normalized)) {
            campaign.setClicksCount(campaign.getClicksCount() + 1);
        } else {
            campaign.setImpressionsCount(campaign.getImpressionsCount() + 1);
        }
        campaign.setUpdatedAt(LocalDateTime.now(DEFAULT_ZONE));
        promoCampaignRepository.save(campaign);
        return true;
    }

    public boolean matchesPlacement(PromoCampaign campaign, String placement) {
        if (placement == null || placement.isBlank() || "ALL".equalsIgnoreCase(placement.trim())) {
            return true;
        }
        String target = campaign.getPlacement();
        return target == null || target.isBlank()
                || "ALL".equalsIgnoreCase(target.trim())
                || target.trim().equalsIgnoreCase(placement.trim());
    }

    public boolean isCampaignActive(PromoCampaign campaign, LocalDateTime now) {
        if (campaign == null || !campaign.isActive()) {
            return false;
        }
        if (campaign.getStartAt() != null && now.isBefore(campaign.getStartAt())) {
            return false;
        }
        if (campaign.getEndAt() != null && now.isAfter(campaign.getEndAt())) {
            return false;
        }
        if ("ANNUAL_FIXED_DATE".equalsIgnoreCase(campaign.getRecurrenceType())) {
            MonthDay startMd = parseMonthDay(campaign.getStartMonthDay());
            MonthDay endMd = parseMonthDay(campaign.getEndMonthDay());
            if (startMd == null || endMd == null) {
                return false;
            }
            MonthDay currentMd = MonthDay.from(now.toLocalDate());
            if (!startMd.isAfter(endMd)) {
                return !currentMd.isBefore(startMd) && !currentMd.isAfter(endMd);
            } else {
                // Cross-year seasonal window (e.g. 12-27 to 01-05)
                return !currentMd.isBefore(startMd) || !currentMd.isAfter(endMd);
            }
        }
        return true;
    }

    public static MonthDay parseMonthDay(String mmDd) {
        if (mmDd == null || mmDd.isBlank()) {
            return null;
        }
        try {
            String[] parts = mmDd.trim().split("-");
            if (parts.length != 2) {
                return null;
            }
            int month = Integer.parseInt(parts[0]);
            int day = Integer.parseInt(parts[1]);
            return MonthDay.of(month, day);
        } catch (Exception e) {
            return null;
        }
    }
}
