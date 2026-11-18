package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.domain.Video;
import com.jmit.preplacement.dto.VideoDtos.*;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.VideoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lists video lessons for everyone and lets faculty add or delete them. */
@Service
public class VideoService {

    private final VideoRepository videos;
    private final TopicRepository topics;
    private final AuditService audit;

    private final TopicAccess access;

    public VideoService(VideoRepository videos, TopicRepository topics, AuditService audit, TopicAccess access) {
        this.access = access;
        this.audit = audit;
        this.videos = videos;
        this.topics = topics;
    }

    @Transactional(readOnly = true)
    public List<VideoView> listAll() {
        return videos.findAllByOrderByIdAsc().stream().filter(v -> access.canSee(v.getTopic(), currentUser()))
                .map(VideoService::view).toList();
    }

    @Transactional(readOnly = true)
    public List<VideoView> listForTopic(Long topicId) {
        access.requireCurrent(topics.findById(topicId).orElseThrow(() -> ApiException.notFound("Topic not found")));
        return videos.findByTopicIdOrderByIdAsc(topicId).stream().map(VideoService::view).toList();
    }

    @Transactional
    public VideoView add(VideoInput in) {
        Topic t = access.requireCurrent(topics.findById(in.topicId()).orElseThrow(() -> ApiException.notFound("Topic not found")));
        YouTubeLinks.Parsed p = YouTubeLinks.parse(in.url());
        String note = in.note() == null || in.note().isBlank() ? null : in.note().trim();
        boolean duplicate = videos.findByTopicIdOrderByIdAsc(t.getId()).stream()
                .anyMatch(v -> v.getKind() == p.kind() && v.getYtId().equals(p.id()));
        if (duplicate) throw ApiException.conflict("This video is already added to this topic.");
        Video saved = videos.save(new Video(t, p.kind(), p.id(), in.title().trim(), note));
        audit.record("video.add", t.getCode(), in.title().trim());
        return view(saved);
    }

    @Transactional
    public void remove(Long id) {
        Video v = videos.findById(id).orElseThrow(() -> ApiException.notFound("Video not found"));
        access.requireCurrent(v.getTopic());
        audit.record("video.remove", v.getTopic().getCode(), v.getTitle());
        videos.delete(v);
    }

    private static Long currentUser() {
        return ((com.jmit.preplacement.security.UserPrincipal) org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getPrincipal()).id();
    }

    private static VideoView view(Video v) {
        return new VideoView(v.getId(), v.getTopic().getId(), v.getTopic().getName(), v.getKind(), v.getTitle(),
                v.getNote(), YouTubeLinks.embedUrl(v.getKind(), v.getYtId()),
                YouTubeLinks.watchUrl(v.getKind(), v.getYtId()));
    }
}
