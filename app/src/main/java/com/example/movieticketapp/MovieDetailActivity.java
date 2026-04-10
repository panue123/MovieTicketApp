package com.example.movieticketapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.movieticketapp.databinding.ActivityMovieDetailBinding;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MovieDetailActivity extends AppCompatActivity {

    private ActivityMovieDetailBinding binding;
    private FirebaseFirestore db;
    private ShowtimeAdapter showtimeAdapter;
    private List<Showtime> showtimeList = new ArrayList<>();
    private String movieId, movieTitle, moviePoster;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMovieDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        movieId = getIntent().getStringExtra("movieId");
        movieTitle = getIntent().getStringExtra("movieTitle");
        moviePoster = getIntent().getStringExtra("moviePoster");
        String genre = getIntent().getStringExtra("movieGenre");
        double rating = getIntent().getDoubleExtra("movieRating", 0);
        String description = getIntent().getStringExtra("movieDescription");

        binding.tvTitle.setText(movieTitle);
        binding.tvGenre.setText(genre);
        binding.tvRating.setText(String.format("★ %.1f", rating));
        binding.tvDescription.setText(description != null ? description : "No description available.");

        Glide.with(this)
                .load(moviePoster)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(binding.imgPoster);

        setupShowtimesRecyclerView();
        loadShowtimes();

        binding.btnBookNow.setOnClickListener(v -> {
            Showtime selected = showtimeAdapter.getSelectedShowtime();
            if (selected == null) {
                Toast.makeText(this, "Please select a showtime first", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, BookingActivity.class);
            intent.putExtra("movieId", movieId);
            intent.putExtra("movieTitle", movieTitle);
            intent.putExtra("moviePoster", moviePoster);
            intent.putExtra("showtimeId", selected.getId());
            intent.putExtra("theaterName", selected.getTheaterName());
            intent.putExtra("showtime", selected.getTime() + " - " + selected.getDate());
            intent.putExtra("price", selected.getPrice());
            startActivity(intent);
        });
    }

    private void setupShowtimesRecyclerView() {
        showtimeAdapter = new ShowtimeAdapter(showtimeList, showtime -> {
            // selection handled inside adapter
        });
        binding.rvShowtimes.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvShowtimes.setAdapter(showtimeAdapter);
    }

    private void loadShowtimes() {
        if (movieId == null) return;
        db.collection("showtimes")
                .whereEqualTo("movieId", movieId)
                .get()
                .addOnSuccessListener(snapshots -> {
                    showtimeList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Showtime s = doc.toObject(Showtime.class);
                        s.setId(doc.getId());
                        showtimeList.add(s);
                    }
                    showtimeAdapter.notifyDataSetChanged();
                    if (showtimeList.isEmpty()) {
                        Toast.makeText(this, "No showtimes available", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load showtimes", Toast.LENGTH_SHORT).show());
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}
