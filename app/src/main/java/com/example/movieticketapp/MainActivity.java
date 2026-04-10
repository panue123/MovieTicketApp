package com.example.movieticketapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.movieticketapp.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private MovieAdapter movieAdapter;
    private TicketAdapter ticketAdapter;
    private List<Movie> movieList = new ArrayList<>();
    private List<Movie> allMovies = new ArrayList<>();
    private List<Ticket> ticketList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String email = mAuth.getCurrentUser().getEmail();
        binding.tvUserName.setText(email != null ? email.split("@")[0] : "User");

        setupAdapters();
        setupBottomNav();
        setupLogout();
        setupSwipeRefresh();

        showMoviesTab();
        loadMovies();
        saveFcmToken();
        DataSeeder.seedAll(db, null);
    }

    private void setupAdapters() {
        movieAdapter = new MovieAdapter(movieList, movie -> {
            Intent i = new Intent(this, MovieDetailActivity.class);
            i.putExtra("movieId", movie.getId());
            i.putExtra("movieTitle", movie.getTitle());
            i.putExtra("movieGenre", movie.getGenre());
            i.putExtra("movieRating", movie.getRating());
            i.putExtra("movieDescription", movie.getDescription());
            i.putExtra("moviePoster", movie.getPosterUrl());
            startActivity(i);
        });
        ticketAdapter = new TicketAdapter(ticketList);
    }

    private void setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_movies) {
                showMoviesTab(); return true;
            } else if (item.getItemId() == R.id.nav_tickets) {
                showTicketsTab(); return true;
            }
            return false;
        });
    }

    private void showMoviesTab() {
        binding.llGenreFilter.setVisibility(android.view.View.VISIBLE);
        binding.swipeRefresh.setEnabled(true);
        binding.rvMovies.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvMovies.setAdapter(movieAdapter);
    }

    private void showTicketsTab() {
        binding.llGenreFilter.setVisibility(android.view.View.GONE);
        binding.swipeRefresh.setEnabled(false);
        binding.rvMovies.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMovies.setAdapter(ticketAdapter);
        loadTickets();
    }

    private void setupLogout() {
        binding.btnLogout.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure?")
                .setPositiveButton("Yes", (d, w) -> {
                    mAuth.signOut();
                    startActivity(new Intent(this, LoginActivity.class));
                    finishAffinity();
                })
                .setNegativeButton("Cancel", null).show());
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeColors(getColor(R.color.primary_color));
        binding.swipeRefresh.setProgressBackgroundColorSchemeColor(getColor(R.color.card_bg));
        binding.swipeRefresh.setOnRefreshListener(this::loadMovies);
    }

    private void loadMovies() {
        binding.swipeRefresh.setRefreshing(true);
        db.collection("movies").get()
            .addOnSuccessListener(snap -> {
                allMovies.clear();
                for (QueryDocumentSnapshot doc : snap) {
                    Movie m = doc.toObject(Movie.class);
                    m.setId(doc.getId());
                    allMovies.add(m);
                }
                movieList.clear();
                movieList.addAll(allMovies);
                movieAdapter.notifyDataSetChanged();
                buildGenreFilter();
                binding.swipeRefresh.setRefreshing(false);
            })
            .addOnFailureListener(e -> {
                binding.swipeRefresh.setRefreshing(false);
                Toast.makeText(this, "Load failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }

    private void loadTickets() {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("tickets").whereEqualTo("userId", uid).get()
            .addOnSuccessListener(snap -> {
                ticketList.clear();
                for (QueryDocumentSnapshot doc : snap) {
                    Ticket t = doc.toObject(Ticket.class);
                    t.setId(doc.getId());
                    ticketList.add(t);
                }
                ticketAdapter.updateList(ticketList);
                if (ticketList.isEmpty())
                    Toast.makeText(this, "No tickets yet. Book a movie!", Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e ->
                Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void buildGenreFilter() {
        binding.llGenreFilter.removeAllViews();
        List<String> genres = new ArrayList<>();
        genres.add("All");
        for (Movie m : allMovies) {
            if (m.getGenre() != null) {
                for (String g : m.getGenre().split(",")) {
                    String t = g.trim();
                    if (!genres.contains(t)) genres.add(t);
                }
            }
        }
        for (String genre : genres) {
            TextView chip = new TextView(this);
            chip.setText(genre);
            chip.setTextColor(getColor(R.color.text_secondary));
            chip.setTextSize(12f);
            chip.setPadding(28, 14, 28, 14);
            chip.setBackgroundResource(R.drawable.bg_genre_chip);
            android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(10);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> filterByGenre(genre, chip));
            binding.llGenreFilter.addView(chip);
        }
        // Auto-select "All"
        if (binding.llGenreFilter.getChildCount() > 0) {
            TextView first = (TextView) binding.llGenreFilter.getChildAt(0);
            first.setTextColor(getColor(R.color.bg_color));
            first.setBackgroundResource(R.drawable.bg_rating_tag);
        }
    }

    private void filterByGenre(String genre, TextView selected) {
        for (int i = 0; i < binding.llGenreFilter.getChildCount(); i++) {
            android.view.View v = binding.llGenreFilter.getChildAt(i);
            if (v instanceof TextView) {
                ((TextView) v).setTextColor(getColor(R.color.text_secondary));
                v.setBackgroundResource(R.drawable.bg_genre_chip);
            }
        }
        selected.setTextColor(getColor(R.color.bg_color));
        selected.setBackgroundResource(R.drawable.bg_rating_tag);
        movieList.clear();
        if ("All".equals(genre)) {
            movieList.addAll(allMovies);
        } else {
            for (Movie m : allMovies) {
                if (m.getGenre() != null && m.getGenre().contains(genre)) movieList.add(m);
            }
        }
        movieAdapter.notifyDataSetChanged();
    }

    private void saveFcmToken() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            if (token != null && mAuth.getCurrentUser() != null)
                db.collection("users").document(mAuth.getCurrentUser().getUid())
                    .update("fcmToken", token);
        });
    }
}