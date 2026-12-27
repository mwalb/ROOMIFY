package com.ROOMIFY.Roomify.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIRoomResponse {
    private String generatedImageUrl;
    private String recommendation;
    private String style;
    private List<LayoutVariation> layouts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LayoutVariation {
        private String id;
        private String name;
        private String imageUrl;
        private String description;
    }
}
