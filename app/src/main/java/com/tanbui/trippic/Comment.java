package com.tanbui.trippic;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Comment {
    private String userName;
    private String commentText;
    private String userId;
    private String commentId;
    private List<String> likes;

    @ServerTimestamp
    private Date timestamp;

    public Comment() {
        likes = new ArrayList<>();
    }

    public Comment(String userName, String commentText) {
        this.userName = userName;
        this.commentText = commentText;
        this.likes = new ArrayList<>();
    }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getCommentText() { return commentText; }
    public void setCommentText(String commentText) { this.commentText = commentText; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getCommentId() { return commentId; }
    public void setCommentId(String commentId) { this.commentId = commentId; }

    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    public List<String> getLikes() { return likes; }
    public void setLikes(List<String> likes) { this.likes = likes; }
}