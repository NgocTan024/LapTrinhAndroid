package com.tanbui.trippic;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AddPostActivity extends AppCompatActivity {

    private ImageView btnBackAddPost;
    private EditText edtAddTitle;
    private AutoCompleteTextView edtAddLocation;
    private Button btnSelectImages, btnUploadPost, btnGPSLocation;
    private TextView tvSelectedCount;
    private RecyclerView rvImagePreview;

    private static final int PICK_IMAGES_CODE = 101;
    private static final int LOCATION_PERMISSION_CODE = 102;

    private List<Uri> imageUriList;
    private List<String> uploadedImageUrlList;
    private int uploadCounter = 0;
    private PreviewAdapter previewAdapter;
    private LocationManager locationManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_post);

        btnBackAddPost = findViewById(R.id.btnBackAddPost);
        edtAddTitle = findViewById(R.id.edtAddTitle);
        edtAddLocation = findViewById(R.id.edtAddLocation);
        btnSelectImages = findViewById(R.id.btnSelectImages);
        btnUploadPost = findViewById(R.id.btnUploadPost);
        btnGPSLocation = findViewById(R.id.btnGPSLocation);
        tvSelectedCount = findViewById(R.id.tvSelectedCount);
        rvImagePreview = findViewById(R.id.rvImagePreview);

        imageUriList = new ArrayList<>();
        uploadedImageUrlList = new ArrayList<>();

        rvImagePreview.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        previewAdapter = new PreviewAdapter();
        rvImagePreview.setAdapter(previewAdapter);


        PlaceAutoSuggestAdapter autoSuggestAdapter = new PlaceAutoSuggestAdapter(this, android.R.layout.simple_dropdown_item_1line);
        edtAddLocation.setAdapter(autoSuggestAdapter);

        btnBackAddPost.setOnClickListener(v -> finish());
        btnGPSLocation.setOnClickListener(v -> getCurrentLocationGPS());

        btnSelectImages.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(intent, "Chọn ảnh"), PICK_IMAGES_CODE);
        });

        btnUploadPost.setOnClickListener(v -> {
            String title = edtAddTitle.getText().toString().trim();
            String location = edtAddLocation.getText().toString().trim();

            if (title.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Vui lòng điền caption và địa điểm nhé!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (imageUriList.isEmpty()) {
                Toast.makeText(this, "Chọn ít nhất 1 tấm ảnh nha ông!", Toast.LENGTH_SHORT).show();
                return;
            }

            uploadImagesToStorage(title, location);
        });
    }


    private class PlaceAutoSuggestAdapter extends ArrayAdapter<String> implements Filterable {
        private List<String> results;

        public PlaceAutoSuggestAdapter(Context context, int resId) {
            super(context, resId);
            results = new ArrayList<>();
        }

        @Override
        public int getCount() { return results.size(); }

        @Override
        public String getItem(int pos) { return results.get(pos); }

        @NonNull
        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override
                protected FilterResults performFiltering(CharSequence constraint) {
                    FilterResults filterResults = new FilterResults();
                    if (constraint != null && constraint.length() >= 2) {
                        List<String> suggestions = getSuggestionsFromOSM(constraint.toString());
                        filterResults.values = suggestions;
                        filterResults.count = suggestions.size();
                    }
                    return filterResults;
                }

                @Override
                protected void publishResults(CharSequence constraint, FilterResults results) {
                    if (results != null && results.count > 0) {
                        PlaceAutoSuggestAdapter.this.results = (List<String>) results.values;
                        notifyDataSetChanged();
                    } else {
                        notifyDataSetInvalidated();
                    }
                }
            };
        }
    }


    private List<String> getSuggestionsFromOSM(String query) {
        List<String> list = new ArrayList<>();
        try {
            String urlString = "https://nominatim.openstreetmap.org/search?q=" +
                    Uri.encode(query) + "&format=json&addressdetails=1&limit=5&countrycodes=vn";
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "TrippicApp/1.0");

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            JSONArray jsonArray = new JSONArray(response.toString());
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                String name = obj.optString("name", "");
                String displayName = obj.optString("display_name", "");

                String finalResult = displayName;
                if (!name.isEmpty() && !displayName.startsWith(name)) {
                    finalResult = name + ", " + displayName;
                }

                finalResult = finalResult.replace(", Việt Nam", "").replace(", Vietnam", "");

                if (!list.contains(finalResult)) {
                    list.add(finalResult);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private void getCurrentLocationGPS() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_CODE);
            return;
        }

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager != null) {
            boolean isGPSEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
            boolean isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

            if (!isGPSEnabled && !isNetworkEnabled) {
                Toast.makeText(this, "Ông chưa bật Định vị (GPS) trên điện thoại kìa!", Toast.LENGTH_SHORT).show();
                return;
            }

            LocationListener locationListener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    locationManager.removeUpdates(this);
                    convertCoordinatesToAddress(location.getLatitude(), location.getLongitude());
                }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override public void onProviderEnabled(@NonNull String provider) {}
                @Override public void onProviderDisabled(@NonNull String provider) {}
            };

            if (isNetworkEnabled) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, locationListener);
            } else if (isGPSEnabled) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener);
            }
        }
    }

    private void convertCoordinatesToAddress(double lat, double lng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String shortAddress = address.getAddressLine(0);
                String featureName = address.getFeatureName();

                if (featureName != null && !featureName.isEmpty() && !shortAddress.contains(featureName)) {
                    if (!featureName.matches("^[0-9A-Za-z/-]+$")) {
                        shortAddress = featureName + ", " + shortAddress;
                    }
                }

                if (shortAddress != null) {
                    shortAddress = shortAddress.replace(", Vietnam", "").replace(", Việt Nam", "");
                    edtAddLocation.setText(shortAddress);
                    edtAddLocation.dismissDropDown();
                }
            }
        } catch (IOException e) {
            Toast.makeText(this, "Lỗi mạng không dịch được địa danh!", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocationGPS();
            } else {
                Toast.makeText(this, "Phải cho phép quyền vị trí thì mới tự lấy tọa độ được!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGES_CODE && resultCode == RESULT_OK && data != null) {
            imageUriList.clear();
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    imageUriList.add(data.getClipData().getItemAt(i).getUri());
                }
                tvSelectedCount.setText("Đã chọn " + imageUriList.size() + " tấm ảnh");
            } else if (data.getData() != null) {
                imageUriList.add(data.getData());
                tvSelectedCount.setText("Đã chọn 1 tấm ảnh");
            }

            if (!imageUriList.isEmpty()) {
                rvImagePreview.setVisibility(View.VISIBLE);
                previewAdapter.notifyDataSetChanged();
            } else {
                rvImagePreview.setVisibility(View.GONE);
            }
        }
    }

    private void uploadImagesToStorage(String title, String location) {
        Toast.makeText(this, "Đang tải ảnh lên hệ thống, vui lòng đợi...", Toast.LENGTH_SHORT).show();
        btnUploadPost.setEnabled(false);

        uploadCounter = 0;
        uploadedImageUrlList.clear();

        for (Uri uri : imageUriList) {
            StorageReference fileRef = FirebaseStorage.getInstance().getReference("post_images")
                    .child(System.currentTimeMillis() + "_" + uploadCounter + ".jpg");

            fileRef.putFile(uri).addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                uploadedImageUrlList.add(downloadUri.toString());
                uploadCounter++;

                if (uploadCounter == imageUriList.size()) {
                    savePostToFirestore(title, location);
                }
            })).addOnFailureListener(e -> {
                btnUploadPost.setEnabled(true);
                Toast.makeText(AddPostActivity.this, "Lỗi tải ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        }
    }


    private void savePostToFirestore(String title, String location) {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String userName = FirebaseAuth.getInstance().getCurrentUser().getDisplayName();
        if (userName == null || userName.isEmpty()) userName = "Khách du lịch";


        DocumentReference newDocRef = FirebaseFirestore.getInstance().collection("posts").document();
        String postId = newDocRef.getId();


        Map<String, Object> postMap = new HashMap<>();
        postMap.put("postId", postId);
        postMap.put("title", title);
        postMap.put("location", location);
        postMap.put("imageUrls", uploadedImageUrlList);
        postMap.put("userId", userId);
        postMap.put("userName", userName);
        postMap.put("timestamp", FieldValue.serverTimestamp());

        newDocRef.set(postMap)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(AddPostActivity.this, "Đăng bài viết thành công! 🎉", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnUploadPost.setEnabled(true);
                    Toast.makeText(AddPostActivity.this, "Lỗi đăng bài: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private class PreviewAdapter extends RecyclerView.Adapter<PreviewAdapter.PreviewViewHolder> {
        @NonNull
        @Override
        public PreviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView imageView = new ImageView(parent.getContext());


            int sizeInDp = 100;
            float scale = parent.getContext().getResources().getDisplayMetrics().density;
            int sizeInPx = (int) (sizeInDp * scale + 0.5f);

            ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(sizeInPx, sizeInPx);
            params.setMargins(0, 0, (int)(12 * scale), 0);

            imageView.setLayoutParams(params);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setBackgroundColor(0xFFEEEEEE);
            return new PreviewViewHolder(imageView);
        }

        @Override
        public void onBindViewHolder(@NonNull PreviewViewHolder holder, int position) {
            Uri imageUri = imageUriList.get(position);
            Glide.with(AddPostActivity.this).load(imageUri).centerCrop().into((ImageView) holder.itemView);
        }

        @Override
        public int getItemCount() { return imageUriList.size(); }
        class PreviewViewHolder extends RecyclerView.ViewHolder { public PreviewViewHolder(@NonNull View itemView) { super(itemView); } }
    }
}