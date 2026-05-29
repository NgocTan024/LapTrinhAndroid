package com.tanbui.trippic;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private DestinationAdapter adapter;
    private List<Destination> destinationList;
    private List<Destination> filteredList;
    private EditText edtSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        recyclerView = findViewById(R.id.recyclerView);
        edtSearch = findViewById(R.id.edtSearch);


        recyclerView.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));

        destinationList = new ArrayList<>();
        filteredList = new ArrayList<>();


        adapter = new DestinationAdapter(this, filteredList);
        recyclerView.setAdapter(adapter);

        loadDestinations();


        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterPosts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });


        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        bottomNavigationView.setSelectedItemId(R.id.nav_home);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                return true;
            } else if (itemId == R.id.nav_add) {
                startActivity(new Intent(HomeActivity.this, AddPostActivity.class));
                return true;
            } else if (itemId == R.id.nav_profile) {
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }

    private void loadDestinations() {
        FirebaseFirestore.getInstance().collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING) // Sắp xếp bài mới nhất lên đầu

                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        return;
                    }
                    if (value != null) {
                        destinationList.clear();
                        for (QueryDocumentSnapshot document : value) {
                            Destination dest = document.toObject(Destination.class);
                            dest.setPostId(document.getId());
                            destinationList.add(dest);
                        }


                        if (edtSearch != null) {
                            filterPosts(edtSearch.getText().toString());
                        }
                    }
                });
    }


    private void filterPosts(String text) {
        filteredList.clear();
        if (text.isEmpty()) {
            filteredList.addAll(destinationList);
        } else {
            String query = text.toLowerCase().trim();
            for (Destination item : destinationList) {

                boolean matchTitle = item.getTitle() != null && item.getTitle().toLowerCase().contains(query);
                boolean matchLocation = item.getLocation() != null && item.getLocation().toLowerCase().contains(query);

                if (matchTitle || matchLocation) {
                    filteredList.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }
}