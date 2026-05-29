package com.tanbui.trippic;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private ImageView btnBackProfile, imgProfileAvatar, btnLogout;
    private TextView tvProfileName, tvAvatarHint;
    private BottomNavigationView bottomNavigationView;


    private RecyclerView rvUserPosts;
    private DestinationAdapter postAdapter;
    private List<Destination> postList;

    private String targetUserId, targetUserName;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private Uri imageUri;


    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    imgProfileAvatar.setImageURI(imageUri);
                    uploadAvatarToFirebase();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();


        btnBackProfile = findViewById(R.id.btnBackProfile);
        imgProfileAvatar = findViewById(R.id.imgProfileAvatar);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvAvatarHint = findViewById(R.id.tvAvatarHint);
        btnLogout = findViewById(R.id.btnLogout);
        bottomNavigationView = findViewById(R.id.bottomNavigationView);
        rvUserPosts = findViewById(R.id.rvUserPosts);

        targetUserId = getIntent().getStringExtra("targetUserId");
        targetUserName = getIntent().getStringExtra("targetUserName");

        boolean isMyProfile = false;

        if (targetUserId == null && mAuth.getCurrentUser() != null) {
            targetUserId = mAuth.getCurrentUser().getUid();
            isMyProfile = true;
        } else if (mAuth.getCurrentUser() != null && targetUserId.equals(mAuth.getCurrentUser().getUid())) {
            isMyProfile = true;
        }


        if (targetUserName != null) {
            tvProfileName.setText(targetUserName);
        }


        if (!isMyProfile) {
            btnLogout.setVisibility(ImageView.GONE);
            tvAvatarHint.setVisibility(TextView.GONE);
        }


        postList = new ArrayList<>();
        postAdapter = new DestinationAdapter(this, postList);
        rvUserPosts.setLayoutManager(new LinearLayoutManager(this));
        rvUserPosts.setAdapter(postAdapter);


        if (targetUserId != null) {
            loadUserProfile();
            loadUserPosts();
        }


        if (isMyProfile) {
            // Click vào Tên để đổi tên
            tvProfileName.setOnClickListener(v -> showEditNameDialog());


            imgProfileAvatar.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                pickImageLauncher.launch(intent);
            });


            btnLogout.setOnClickListener(v -> {
                mAuth.signOut();
                startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
                finishAffinity();
            });
        }


        if (btnBackProfile != null) {
            btnBackProfile.setOnClickListener(v -> onBackPressed());
        }


        if (bottomNavigationView != null) {
            bottomNavigationView.getMenu().findItem(R.id.nav_profile).setChecked(true);
            bottomNavigationView.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_profile) return true;
                if (id == R.id.nav_home) {
                    Intent intent = new Intent(ProfileActivity.this, HomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                    return true;
                }
                if (id == R.id.nav_add) {
                    Intent intent = new Intent(ProfileActivity.this, AddPostActivity.class);
                    startActivity(intent);
                    finish();
                    return true;
                }
                return false;
            });
        }
    }


    private void loadUserProfile() {
        db.collection("users").document(targetUserId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        String avatarUrl = documentSnapshot.getString("avatarUrl");

                        if (name != null && !name.isEmpty()) {
                            tvProfileName.setText(name);
                        }
                        if (avatarUrl != null && !avatarUrl.isEmpty() && !isDestroyed()) {
                            Glide.with(ProfileActivity.this).load(avatarUrl).circleCrop().into(imgProfileAvatar);
                        }
                    }
                });
    }


    private void loadUserPosts() {
        db.collection("posts")
                .whereEqualTo("userId", targetUserId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    postList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Destination dest = doc.toObject(Destination.class);
                        postList.add(dest);
                    }
                    postAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Không thể tải bài viết", Toast.LENGTH_SHORT).show());
    }


    private void showEditNameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Đổi tên hiển thị");

        final EditText input = new EditText(this);
        input.setText(tvProfileName.getText().toString());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT);
        input.setLayoutParams(lp);
        builder.setView(input);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                Map<String, Object> userUpdate = new HashMap<>();
                userUpdate.put("name", newName);


                db.collection("users").document(targetUserId)
                        .set(userUpdate, SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            tvProfileName.setText(newName);
                            Toast.makeText(this, "Đổi tên thành công!", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Lỗi lưu tên: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
        builder.setNegativeButton("Hủy", (dialog, which) -> dialog.cancel());
        builder.show();
    }


    private void uploadAvatarToFirebase() {
        if (imageUri != null && mAuth.getCurrentUser() != null) {
            Toast.makeText(this, "Đang tải ảnh lên...", Toast.LENGTH_SHORT).show();
            StorageReference storageRef = FirebaseStorage.getInstance().getReference()
                    .child("avatars/" + mAuth.getCurrentUser().getUid() + ".jpg");

            storageRef.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String downloadUrl = uri.toString();

                        Map<String, Object> userUpdate = new HashMap<>();
                        userUpdate.put("avatarUrl", downloadUrl);


                        db.collection("users").document(mAuth.getCurrentUser().getUid())
                                .set(userUpdate, SetOptions.merge())
                                .addOnSuccessListener(aVoid -> Toast.makeText(ProfileActivity.this, "Cập nhật Avatar thành công!", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(ProfileActivity.this, "Lỗi lưu Avatar: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    }))
                    .addOnFailureListener(e -> Toast.makeText(ProfileActivity.this, "Lỗi tải ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }


    @Override
    public void onBackPressed() {
        Intent intent = new Intent(ProfileActivity.this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}