package com.example.mediaportal.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "podcasts")
public class Podcast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @OneToMany(mappedBy = "podcast", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number ASC")
    private List<PodcastEpisode> episodes = new ArrayList<>();

    protected Podcast() {
    }

    public Podcast(String title) {
        this.title = title;
    }

    public void addEpisode(PodcastEpisode episode) {
        episodes.add(episode);
        episode.setPodcast(this);
    }

    public void removeEpisode(PodcastEpisode episode) {
        episodes.remove(episode);
        episode.setPodcast(null);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public List<PodcastEpisode> getEpisodes() { return episodes; }
}
