package com.tanbui.trippic;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class DestinationAdapter extends RecyclerView.Adapter<DestinationAdapter.ViewHolder> {

    private Context context;
    private List<Destination> destinationList;

    public DestinationAdapter(Context context, List<Destination> destinationList) {
        this.context = context;
        this.destinationList = destinationList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_destination, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Destination destination = destinationList.get(position);

        holder.tvTitle.setText(destination.getTitle());
        holder.tvLocation.setText(destination.getLocation());
        holder.tvAuthor.setText(destination.getUserName());

        if (destination.getImageUrls() != null && !destination.getImageUrls().isEmpty()) {
            Glide.with(context).load(destination.getImageUrls().get(0)).into(holder.imgPost);

            if (destination.getImageUrls().size() > 1) {
                holder.cardImageCount.setVisibility(View.VISIBLE);
                holder.tvImageCountBadge.setText("1/" + destination.getImageUrls().size());
            } else {
                holder.cardImageCount.setVisibility(View.GONE);
            }
        }


        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailActivity.class);
            intent.putExtra("postId", destination.getPostId());
            intent.putExtra("title", destination.getTitle());
            intent.putExtra("location", destination.getLocation());
            intent.putExtra("userName", destination.getUserName());


            intent.putExtra("userId", destination.getUserId());

            if (destination.getImageUrls() != null && !destination.getImageUrls().isEmpty()) {
                intent.putExtra("imageUrl", destination.getImageUrls().get(0));
            }
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return destinationList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        public ImageView imgPost;
        public TextView tvTitle, tvLocation, tvAuthor, tvImageCountBadge;
        public CardView cardImageCount;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgPost = itemView.findViewById(R.id.imgPost);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvAuthor = itemView.findViewById(R.id.tvAuthor);
            cardImageCount = itemView.findViewById(R.id.cardImageCount);
            tvImageCountBadge = itemView.findViewById(R.id.tvImageCountBadge);
        }
    }
}