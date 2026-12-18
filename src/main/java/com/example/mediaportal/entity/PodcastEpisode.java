package com.example.mediaportal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "podcast_episodes")
public class PodcastEpisode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "podcast_id", nullable = false)
    private Podcast podcast;

    @Column(name = "episode_number", nullable = false)
    private int number;

    @Column(nullable = false)
    private String title;

    @Column(name = "audio_url", nullable = false, length = 2048)
    private String audioUrl;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    protected PodcastEpisode() {
    }

    public PodcastEpisode(int number, String title, String audioUrl, int durationSeconds) {
        this.number = number;
        this.title = title;
        this.audioUrl = audioUrl;
        this.durationSeconds = durationSeconds;
    }

    public Long getId() { return id; }
    public Podcast getPodcast() { return podcast; }
    void setPodcast(Podcast podcast) { this.podcast = podcast; }
    public int getNumber() { return number; }
    public void setNumber(int number) { this.number = number; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAudioUrl() { return audioUrl; }
    public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }
    public int getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }
}
