package de.fw.wipu.track;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import de.fw.wipu.Graticule;
import jakarta.ws.rs.BadRequestException;

import java.time.LocalDate;

public class TrackInput {
    @JsonProperty(value = "title", required = true)
    private String title;
    @JsonProperty(value = "description", required = true)
    private String description;

    private boolean geohashCampaign;
    private Graticule geohashGraticule;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate geohashDate;

    public TrackInput() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isGeohashCampaign() {
        return geohashCampaign;
    }

    public void setGeohashCampaign(boolean geohashCampaign) {
        this.geohashCampaign = geohashCampaign;
    }

    public Graticule getGeohashGraticule() {
        return geohashGraticule;
    }

    public void setGeohashGraticule(Graticule geohashGraticule) {
        this.geohashGraticule = geohashGraticule;
    }

    public LocalDate getGeohashDate() {
        return geohashDate;
    }

    public void setGeohashDate(LocalDate geohashDate) {
        this.geohashDate = geohashDate;
    }

    public void validate() {
        if (!geohashCampaign && (geohashGraticule != null || geohashDate != null)) {
            throw new BadRequestException("Geohash overrides require geohashCampaign=true");
        }
    }
}
