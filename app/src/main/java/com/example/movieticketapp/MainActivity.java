package com.example.movieticketapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.movieticketapp.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private MovieAdapter movieAdapter;
    private TicketAdapter ticketAdapter;
    private List<Movie> movieList;
    private List<Ticket> ticketList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        binding.tvUserName.setText(currentUser.getEmail().split("@")[0]);

        setupViews();
        loadMovies(); // Mặc định hiện danh sách phim

        binding.bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_movies) {
                showMovies(true);
            } else if (item.getItemId() == R.id.nav_tickets) {
                showMovies(false);
                loadMyTickets();
            }
            return true;
        });

        binding.btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void setupViews() {
        // Setup Movie List
        movieList = new ArrayList<>();
        movieAdapter = new MovieAdapter(movieList, movie -> {
            Intent intent = new Intent(MainActivity.this, BookingActivity.class);
            intent.putExtra("movieTitle", movie.getTitle());
            startActivity(intent);
        });
        binding.rvMovies.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 2));
        binding.rvMovies.setAdapter(movieAdapter);

        // Setup Ticket List (Dùng chung RecyclerView hoặc tạo cái mới ẩn/hiện)
        ticketList = new ArrayList<>();
        ticketAdapter = new TicketAdapter(ticketList);
    }

    private void showMovies(boolean isShowMovies) {
        if (isShowMovies) {
            binding.rvMovies.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 2));
            binding.rvMovies.setAdapter(movieAdapter);
            loadMovies();
        } else {
            binding.rvMovies.setLayoutManager(new LinearLayoutManager(this));
            binding.rvMovies.setAdapter(ticketAdapter);
        }
    }

    private void loadMovies() {
        db.collection("movies").get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                movieList.clear();
                for (QueryDocumentSnapshot doc : task.getResult()) {
                    Movie movie = doc.toObject(Movie.class);
                    movie.setId(doc.getId());
                    movieList.add(movie);
                }
                movieAdapter.notifyDataSetChanged();
            }
        });
    }

    private void loadMyTickets() {
        String userId = mAuth.getCurrentUser().getUid();
        db.collection("tickets")
                .whereEqualTo("userId", userId)
                .orderBy("time", Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        ticketList.clear();
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            Ticket ticket = doc.toObject(Ticket.class);
                            ticketList.add(ticket);
                        }
                        ticketAdapter.notifyDataSetChanged();
                        if (ticketList.isEmpty()) {
                            Toast.makeText(this, "Bạn chưa có vé nào!", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Lỗi: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}