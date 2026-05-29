package com.tanbui.trippic;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class CommentActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EditText edtCommentContent;
    private Button btnSendComment;
    private ImageView btnBackComment;

    private CommentAdapter adapter;
    private List<Comment> commentList;
    private String postId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comment);

        postId = getIntent().getStringExtra("postId");

        recyclerView = findViewById(R.id.recyclerViewComments);
        edtCommentContent = findViewById(R.id.edtCommentContent);
        btnSendComment = findViewById(R.id.btnSendComment);
        btnBackComment = findViewById(R.id.btnBackComment);

        btnBackComment.setOnClickListener(v -> finish());

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        commentList = new ArrayList<>();
        adapter = new CommentAdapter(commentList);
        recyclerView.setAdapter(adapter);

        listenForComments();

        btnSendComment.setOnClickListener(v -> {
            String commentText = edtCommentContent.getText().toString().trim();
            if (commentText.isEmpty()) return;

            String userName = FirebaseAuth.getInstance().getCurrentUser().getDisplayName();
            String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            if (userName == null || userName.isEmpty()) userName = "Khách du lịch";

            Comment newComment = new Comment(userName, commentText);
            newComment.setUserId(userId);

            if (postId != null) {
                FirebaseFirestore.getInstance().collection("posts").document(postId)
                        .collection("comments").add(newComment)
                        .addOnSuccessListener(documentReference -> edtCommentContent.setText(""))
                        .addOnFailureListener(e -> Toast.makeText(CommentActivity.this, "Lỗi gửi bình luận!", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void listenForComments() {
        if (postId == null) return;

        FirebaseFirestore.getInstance().collection("posts").document(postId)
                .collection("comments").orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        commentList.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Comment comment = doc.toObject(Comment.class);
                            if (comment != null) {
                                comment.setCommentId(doc.getId());
                                commentList.add(comment);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        if (commentList.size() > 0) {
                            recyclerView.smoothScrollToPosition(commentList.size() - 1);
                        }
                    }
                });
    }

    private class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {
        private List<Comment> list;
        public CommentAdapter(List<Comment> list) { this.list = list; }

        @NonNull
        @Override
        public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
            return new CommentViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
            Comment c = list.get(position);
            holder.tvCommentUser.setText(c.getUserName());
            holder.tvCommentText.setText(c.getCommentText());


            holder.tvCommentUser.setOnClickListener(v -> {
                if (c.getUserId() != null) {
                    Intent intent = new Intent(CommentActivity.this, ProfileActivity.class);
                    intent.putExtra("targetUserId", c.getUserId());
                    startActivity(intent);
                }
            });



            String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            List<String> likes = c.getLikes();
            if (likes == null) likes = new ArrayList<>();

            boolean isLiked = likes.contains(currentUserId);


            if (isLiked) {
                holder.tvHeartIcon.setText("❤️");
            } else {
                holder.tvHeartIcon.setText("♡");
            }
            holder.tvLikeCount.setText(String.valueOf(likes.size()));

            // Bắt sự kiện bấm vào Trái tim
            holder.tvHeartIcon.setOnClickListener(v -> {
                List<String> currentLikes = c.getLikes();
                if (currentLikes == null) currentLikes = new ArrayList<>();

                if (currentLikes.contains(currentUserId)) {
                    currentLikes.remove(currentUserId); // Rút tim
                } else {
                    currentLikes.add(currentUserId); // Thả tim
                }

                if (postId != null && c.getCommentId() != null) {
                    FirebaseFirestore.getInstance().collection("posts").document(postId)
                            .collection("comments").document(c.getCommentId())
                            .update("likes", currentLikes);
                }
            });
            // ---------------------------

            holder.itemView.setOnLongClickListener(v -> {
                if (c.getUserId() != null && c.getUserId().equals(currentUserId)) {
                    new AlertDialog.Builder(CommentActivity.this)
                            .setTitle("Xóa bình luận")
                            .setMessage("Ông có muốn thu hồi bình luận này không?")
                            .setPositiveButton("Xóa luôn", (dialog, which) -> {
                                if (postId != null && c.getCommentId() != null) {
                                    FirebaseFirestore.getInstance().collection("posts").document(postId)
                                            .collection("comments").document(c.getCommentId())
                                            .delete();
                                }
                            })
                            .setNegativeButton("Hủy", null)
                            .show();
                    return true;
                } else {
                    Toast.makeText(CommentActivity.this, "Chỉ được xóa bình luận của mình thôi!", Toast.LENGTH_SHORT).show();
                    return false;
                }
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class CommentViewHolder extends RecyclerView.ViewHolder {
            TextView tvCommentUser, tvCommentText, tvHeartIcon, tvLikeCount;
            public CommentViewHolder(@NonNull View itemView) {
                super(itemView);
                tvCommentUser = itemView.findViewById(R.id.tvCommentUser);
                tvCommentText = itemView.findViewById(R.id.tvCommentText);
                tvHeartIcon = itemView.findViewById(R.id.tvHeartIcon);
                tvLikeCount = itemView.findViewById(R.id.tvLikeCount);
            }
        }
    }
}