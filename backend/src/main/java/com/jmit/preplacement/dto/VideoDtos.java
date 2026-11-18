package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Video;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request and response shapes for video lessons. */
public final class VideoDtos {
    private VideoDtos() { }

    /** What a teacher sends: any normal YouTube link (video or playlist), pasted as is. */
    public record VideoInput(
            @NotNull Long topicId,
            @NotBlank @Size(max = 300) String url,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 500) String note) { }

    /** embedUrl is ready for an iframe (privacy-enhanced youtube-nocookie domain). watchUrl opens it on YouTube. */
    public record VideoView(Long id, Long topicId, String topicName, Video.Kind kind, String title, String note,
                            String embedUrl, String watchUrl) { }
}
