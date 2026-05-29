package com.tanbui.trippic;

import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Destination {
    private String postId;
    private String title;
    private String location;
    private List<String> imageUrls;
    private String userId;
    private String userName;
    private List<String> likes;

    @ServerTimestamp
    private Date timestamp;

    public Destination() {
    }

    public Destination(String title, String location, List<String> imageUrls, String userId, String userName) {
        this.title = title;
        this.location = location;
        this.imageUrls = imageUrls;
        this.userId = userId;
        this.userName = userName;
        this.likes = new ArrayList<>();
    }

    @Exclude
    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    public List<String> getLikes() {
        if (likes == null) likes = new ArrayList<>();
        return likes;
    }
    public void setLikes(List<String> likes) { this.likes = likes; }
}