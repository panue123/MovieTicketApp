package com.example.movieticketapp;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class DataSeeder {

    public static void seedMovies(FirebaseFirestore db, Runnable onDone) {
        String[][] movies = {
            {
                "Spider-Man: No Way Home",
                "Action, Sci-Fi",
                "https://image.tmdb.org/t/p/w500/1g0zzZpvAfKAHiJoMGWrAFMHDqb.jpg",
                "8.3",
                "Peter Parker seeks help from Doctor Strange when his identity as Spider-Man is revealed, but things go wrong and multiverse villains appear."
            },
            {
                "Avengers: Endgame",
                "Action, Adventure",
                "https://image.tmdb.org/t/p/w500/or06FN3Dka5tukK1e9sl16pB3iy.jpg",
                "8.4",
                "After the devastating events of Infinity War, the Avengers assemble once more to reverse Thanos's actions and restore balance to the universe."
            },
            {
                "The Batman",
                "Action, Crime",
                "https://image.tmdb.org/t/p/w500/74xTEgt7R36Fpooo50r9T25onhq.jpg",
                "7.8",
                "Batman ventures into Gotham City's underworld when a sadistic killer leaves behind a trail of cryptic clues targeting Gotham's elite."
            },
            {
                "Top Gun: Maverick",
                "Action, Drama",
                "https://image.tmdb.org/t/p/w500/62HCnUTziyWcpDaBO2i1DX17ljH.jpg",
                "8.3",
                "After thirty years, Maverick is still pushing the envelope as a top naval aviator, but must confront ghosts of his past when he leads a dangerous mission."
            },
            {
                "Doctor Strange in the Multiverse of Madness",
                "Action, Fantasy",
                "https://image.tmdb.org/t/p/w500/9Gtg2DzBhmYamXBS1hKAhiwbBKS.jpg",
                "6.9",
                "Doctor Strange teams with a mysterious teenager who can travel between multiverses, but their journey unleashes a terrifying enemy determined to destroy them."
            },
            {
                "Black Panther: Wakanda Forever",
                "Action, Adventure",
                "https://image.tmdb.org/t/p/w500/sv1xJUazXeYqALzczSZ3O6nkH75.jpg",
                "7.3",
                "The people of Wakanda fight to protect their home from intervening world powers as they mourn the death of King T'Challa."
            },
            {
                "Interstellar",
                "Sci-Fi, Drama",
                "https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
                "8.6",
                "A team of explorers travel through a wormhole in space in an attempt to ensure humanity's survival as Earth faces environmental collapse."
            },
            {
                "Inception",
                "Sci-Fi, Thriller",
                "https://image.tmdb.org/t/p/w500/9gk7adHYeDvHkCSEqAvQNLV5Uge.jpg",
                "8.8",
                "A thief who steals corporate secrets through dream-sharing technology is given the inverse task of planting an idea into the mind of a C.E.O."
            }
        };

        final int[] count = {0};
        for (String[] m : movies) {
            Map<String, Object> movie = new HashMap<>();
            movie.put("title", m[0]);
            movie.put("genre", m[1]);
            movie.put("posterUrl", m[2]);
            movie.put("rating", Double.parseDouble(m[3]));
            movie.put("description", m[4]);

            db.collection("movies").add(movie).addOnSuccessListener(ref -> {
                createShowtimesForMovie(db, ref.getId());
                count[0]++;
                if (count[0] == movies.length && onDone != null) onDone.run();
            });
        }
    }

    public static void seedAll(FirebaseFirestore db, Runnable onDone) {
        // Theaters
        Map<String, Object> cgv = new HashMap<>();
        cgv.put("name", "CGV Vincom Center");
        cgv.put("address", "72 Le Thanh Ton, Q.1, TP.HCM");
        db.collection("theaters").document("theater_cgv").set(cgv);

        Map<String, Object> lotte = new HashMap<>();
        lotte.put("name", "Lotte Cinema Nowzone");
        lotte.put("address", "235 Nguyen Van Cu, Q.1, TP.HCM");
        db.collection("theaters").document("theater_lotte").set(lotte);

        // Check if movies exist, if not seed them
        db.collection("movies").limit(1).get().addOnSuccessListener(snap -> {
            if (snap.isEmpty()) {
                seedMovies(db, onDone);
            } else {
                // Movies exist, just seed showtimes if missing
                db.collection("showtimes").limit(1).get().addOnSuccessListener(s2 -> {
                    if (s2.isEmpty()) {
                        db.collection("movies").get().addOnSuccessListener(allMovies -> {
                            for (com.google.firebase.firestore.QueryDocumentSnapshot doc : allMovies) {
                                createShowtimesForMovie(db, doc.getId());
                            }
                            if (onDone != null) onDone.run();
                        });
                    } else {
                        if (onDone != null) onDone.run();
                    }
                });
            }
        });
    }

    private static void createShowtimesForMovie(FirebaseFirestore db, String movieId) {
        String[][] slots = {
            {"14:00", "25/05/2025", "theater_cgv",   "CGV Vincom Center",      "90000"},
            {"17:30", "25/05/2025", "theater_cgv",   "CGV Vincom Center",      "90000"},
            {"20:00", "25/05/2025", "theater_cgv",   "CGV Vincom Center",      "110000"},
            {"15:00", "25/05/2025", "theater_lotte", "Lotte Cinema Nowzone",   "85000"},
            {"19:30", "25/05/2025", "theater_lotte", "Lotte Cinema Nowzone",   "100000"},
            {"14:00", "26/05/2025", "theater_cgv",   "CGV Vincom Center",      "90000"},
            {"20:30", "26/05/2025", "theater_lotte", "Lotte Cinema Nowzone",   "110000"},
        };

        for (String[] slot : slots) {
            Map<String, Object> s = new HashMap<>();
            s.put("movieId", movieId);
            s.put("theaterId", slot[2]);
            s.put("theaterName", slot[3]);
            s.put("time", slot[0]);
            s.put("date", slot[1]);
            s.put("price", Double.parseDouble(slot[4]));
            s.put("availableSeats", 48);
            s.put("bookedSeats", new ArrayList<>());
            db.collection("showtimes").add(s);
        }
    }
}