package com.tanbui.trippic;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class DetailActivity extends AppCompatActivity {

    private ImageView btnBackDetail, imgDetailAvatar;
    private ViewPager2 viewPagerImages;
    private TextView tvTitleDetail, tvLocationDetail, tvAuthorDetail;
    private TextView btnLikeDetail, btnCommentDetail, btnShareDetail, btnSaveDetail;

    private String postId, title, location, userName, imageUrl, authorId;
    private boolean isLiked = false;
    private boolean isSaved = false;

    private ImageSliderAdapter sliderAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);


        btnBackDetail = findViewById(R.id.btnBackDetail);
        viewPagerImages = findViewById(R.id.viewPagerImages);
        imgDetailAvatar = findViewById(R.id.imgDetailAvatar);
        tvTitleDetail = findViewById(R.id.tvTitleDetail);
        tvLocationDetail = findViewById(R.id.tvLocationDetail);
        tvAuthorDetail = findViewById(R.id.tvAuthorDetail);

        btnLikeDetail = findViewById(R.id.btnLikeDetail);
        btnCommentDetail = findViewById(R.id.btnCommentDetail);
        btnShareDetail = findViewById(R.id.btnShareDetail);
        btnSaveDetail = findViewById(R.id.btnSaveDetail);


        btnLikeDetail.bringToFront();
        btnCommentDetail.bringToFront();
        btnShareDetail.bringToFront();
        btnSaveDetail.bringToFront();


        postId = getIntent().getStringExtra("postId");
        title = getIntent().getStringExtra("title");
        location = getIntent().getStringExtra("location");
        userName = getIntent().getStringExtra("userName");
        imageUrl = getIntent().getStringExtra("imageUrl");

        tvTitleDetail.setText(title);
        tvLocationDetail.setText(location);
        tvAuthorDetail.setText(userName != null ? userName : "Khách du lịch");


        if (postId != null) {
            FirebaseFirestore.getInstance().collection("posts").document(postId)
                    .get().addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {


                            authorId = documentSnapshot.getString("userId");


                            loadAuthorAvatar();


                            List<String> firebaseImages = (List<String>) documentSnapshot.get("imageUrls");
                            if (firebaseImages != null && !firebaseImages.isEmpty()) {
                                setupImageSlider(firebaseImages);
                            } else {
                                Destination dest = documentSnapshot.toObject(Destination.class);
                                if (dest != null && dest.getImageUrls() != null && !dest.getImageUrls().isEmpty()) {
                                    setupImageSlider(dest.getImageUrls());
                                } else if (imageUrl != null) {
                                    List<String> singleImage = new ArrayList<>();
                                    singleImage.add(imageUrl);
                                    setupImageSlider(singleImage);
                                }
                            }
                        }
                    });
        }

        btnBackDetail.setOnClickListener(v -> finish());

        // --- XỬ LÝ CLICK CÁC NÚT TƯƠNG TÁC ---
        btnLikeDetail.setOnClickListener(v -> {
            isLiked = !isLiked;
            btnLikeDetail.setText(isLiked ? "❤️" : "♡");
            Toast.makeText(this, isLiked ? "Đã thích bài viết!" : "Đã bỏ thích!", Toast.LENGTH_SHORT).show();
        });

        btnSaveDetail.setOnClickListener(v -> {
            isSaved = !isSaved;
            if(isSaved){
                btnSaveDetail.setText("🔖");
                Toast.makeText(this, "Đã lưu bài viết!", Toast.LENGTH_SHORT).show();
            } else {
                btnSaveDetail.setText("💾");
                Toast.makeText(this, "Đã bỏ lưu!", Toast.LENGTH_SHORT).show();
            }
        });

        btnCommentDetail.setOnClickListener(v -> {
            Intent intent = new Intent(DetailActivity.this, CommentActivity.class);
            intent.putExtra("postId", postId);
            startActivity(intent);
        });

        btnShareDetail.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "Ê, xem bài viết \"" + title + "\" trên app Trippic nè!");
            startActivity(Intent.createChooser(shareIntent, "Chia sẻ bài viết"));
        });
    }

    private void loadAuthorAvatar() {
        if (authorId == null) return;
        FirebaseFirestore.getInstance().collection("users").document(authorId)
                .get().addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String avatarUrl = documentSnapshot.getString("avatarUrl");
                        if (avatarUrl != null && !avatarUrl.isEmpty() && !isDestroyed()) {
                            Glide.with(DetailActivity.this).load(avatarUrl).circleCrop().into(imgDetailAvatar);
                        }
                    }
                });

        imgDetailAvatar.setOnClickListener(v -> goToProfile());
        tvAuthorDetail.setOnClickListener(v -> goToProfile());
    }


    private void setupImageSlider(List<String> images) {
        sliderAdapter = new ImageSliderAdapter(DetailActivity.this, images, position -> {

            if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
            String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();


            if (currentUserId.equals(authorId)) {
                new AlertDialog.Builder(DetailActivity.this)
                        .setTitle("Xóa bài viết")
                        .setMessage("Bạn có chắc chắn muốn xóa bài viết này vĩnh viễn không?")
                        .setPositiveButton("Xóa", (dialog, which) -> {
                            FirebaseFirestore.getInstance().collection("posts").document(postId)
                                    .delete()
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(DetailActivity.this, "Đã xóa bài viết thành công!", Toast.LENGTH_SHORT).show();


                                        Intent intent = new Intent(DetailActivity.this, HomeActivity.class);
                                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                        startActivity(intent);
                                        finish();
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(DetailActivity.this, "Lỗi khi xóa: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    });
                        })
                        .setNegativeButton("Hủy", null)
                        .show();
            } else {
                Toast.makeText(DetailActivity.this, "Bạn chỉ có thể xóa bài viết của chính mình!", Toast.LENGTH_SHORT).show();
            }
        });
        viewPagerImages.setAdapter(sliderAdapter);
    }

    private void goToProfile() {
        Intent intent = new Intent(DetailActivity.this, ProfileActivity.class);
        intent.putExtra("targetUserId", authorId);
        intent.putExtra("targetUserName", userName);
        startActivity(intent);
    }
}