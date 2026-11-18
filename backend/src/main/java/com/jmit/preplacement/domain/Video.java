package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A YouTube lesson attached to a topic. We store only the YouTube id (never a file), so the app hosts no video.
 * kind says whether ytId is a single video or a whole playlist; the player embeds either one.
 */
@Entity
@Table(name = "videos", indexes = @Index(name = "idx_videos_topic", columnList = "topic_id"))
public class Video {

    public enum Kind { VIDEO, PLAYLIST }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Kind kind;

    @Column(name = "yt_id", nullable = false, length = 64)
    private String ytId;

    @Column(nullable = false, length = 200)
    private String title;

    /** Optional line from the teacher, e.g. "Watch lectures 1-5 first". */
    @Column(length = 500)
    private String note;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Video() { }

    public Video(Topic topic, Kind kind, String ytId, String title, String note) {
        this.topic = topic;
        this.kind = kind;
        this.ytId = ytId;
        this.title = title;
        this.note = note;
    }

    public Long getId() { return id; }
    public Topic getTopic() { return topic; }
    public Kind getKind() { return kind; }
    public String getYtId() { return ytId; }
    public String getTitle() { return title; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
