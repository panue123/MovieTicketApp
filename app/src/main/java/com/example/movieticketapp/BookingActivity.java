package com.example.movieticketapp;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.bumptech.glide.Glide;
import com.example.movieticketapp.databinding.ActivityBookingBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BookingActivity extends AppCompatActivity {

    private ActivityBookingBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private SeatAdapter seatAdapter;
    private List<String> selectedSeats = new ArrayList<>();

    private String movieId, movieTitle, moviePoster, showtimeId, theaterName, showtime;
    private double pricePerSeat;

    private static final String[] ROWS = {"A", "B", "C", "D", "E", "F"};
    private static final int COLS = 8;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        movieId = getIntent().getStringExtra("movieId");
        movieTitle = getIntent().getStringExtra("movieTitle");
        moviePoster = getIntent().getStringExtra("moviePoster");
        showtimeId = getIntent().getStringExtra("showtimeId");
        theaterName = getIntent().getStringExtra("theaterName");
        showtime = getIntent().getStringExtra("showtime");
        pricePerSeat = getIntent().getDoubleExtra("price", 90000);

        binding.tvMovieName.setText(movieTitle);
        binding.tvTheaterName.setText(theaterName);
        binding.tvShowtime.setText(showtime);

        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        binding.tvPricePerSeat.setText(fmt.format(pricePerSeat) + " VND / seat");

        Glide.with(this)
                .load(moviePoster)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(binding.imgMoviePoster);

        loadBookedSeatsAndSetup();
        binding.btnConfirmBooking.setOnClickListener(v -> confirmBooking());
    }

    private void loadBookedSeatsAndSetup() {
        if (showtimeId == null) { setupSeats(new ArrayList<>()); return; }
        db.collection("showtimes").document(showtimeId).get()
                .addOnSuccessListener(doc -> {
                    List<String> booked = new ArrayList<>();
                    if (doc.exists()) {
                        Object obj = doc.get("bookedSeats");
                        if (obj instanceof List) {
                            for (Object o : (List<?>) obj) booked.add(o.toString());
                        }
                    }
                    setupSeats(booked);
                })
                .addOnFailureListener(e -> setupSeats(new ArrayList<>()));
    }

    private void setupSeats(List<String> bookedSeats) {
        List<String> allSeats = new ArrayList<>();
        for (String row : ROWS) {
            for (int col = 1; col <= COLS; col++) {
                allSeats.add(row + col);
            }
        }
        seatAdapter = new SeatAdapter(allSeats, bookedSeats, seats -> {
            selectedSeats = seats;
            updatePriceSummary();
        });
        binding.rvSeats.setLayoutManager(new GridLayoutManager(this, COLS));
        binding.rvSeats.setAdapter(seatAdapter);
        updatePriceSummary();
    }

    private void updatePriceSummary() {
        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        if (selectedSeats.isEmpty()) {
            binding.tvSelectedSeats.setText("No seats selected");
            binding.tvTotalPrice.setText("0 VND");
        } else {
            binding.tvSelectedSeats.setText("Seats: " + String.join(", ", selectedSeats));
            binding.tvTotalPrice.setText(fmt.format(selectedSeats.size() * pricePerSeat) + " VND");
        }
    }

    private void confirmBooking() {
        if (mAuth.getCurrentUser() == null) return;
        if (selectedSeats.isEmpty()) {
            Toast.makeText(this, "Please select at least one seat", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.btnConfirmBooking.setEnabled(false);
        String uid = mAuth.getCurrentUser().getUid();
        double total = selectedSeats.size() * pricePerSeat;

        String time = showtime, date = "";
        if (showtime != null && showtime.contains(" - ")) {
            String[] parts = showtime.split(" - ");
            time = parts[0].trim();
            date = parts.length > 1 ? parts[1].trim() : "";
        }

        Map<String, Object> ticket = new HashMap<>();
        ticket.put("userId", uid);
        ticket.put("movieId", movieId);
        ticket.put("movieTitle", movieTitle);
        ticket.put("showtimeId", showtimeId);
        ticket.put("theaterName", theaterName);
        ticket.put("time", time);
        ticket.put("date", date);
        ticket.put("seats", new ArrayList<>(selectedSeats));
        ticket.put("totalPrice", total);
        ticket.put("status", "Paid");
        ticket.put("createdAt", System.currentTimeMillis());

        db.collection("tickets").add(ticket)
                .addOnSuccessListener(ref -> {
                    if (showtimeId != null) {
                        db.collection("showtimes").document(showtimeId)
                                .update("bookedSeats", FieldValue.arrayUnion(selectedSeats.toArray()));
                    }
                    scheduleNotification(movieTitle, theaterName, showtime);
                    Toast.makeText(this, "Booking confirmed! Enjoy the movie!", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    binding.btnConfirmBooking.setEnabled(true);
                    Toast.makeText(this, "Booking failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void scheduleNotification(String title, String theater, String time) {
        createNotificationChannel();
        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("title", "Movie Reminder");
        intent.putExtra("message", title + " at " + theater + " - " + time);

        PendingIntent pi = PendingIntent.getBroadcast(this, (int) System.currentTimeMillis(),
                intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        long trigger = System.currentTimeMillis() + 30 * 60 * 1000L;
        if (am != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, trigger, pi);
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel("movie_reminders",
                    getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription(getString(R.string.channel_desc));
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}