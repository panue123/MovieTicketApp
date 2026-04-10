package com.example.movieticketapp;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.movieticketapp.databinding.ItemShowtimeBinding;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class ShowtimeAdapter extends RecyclerView.Adapter<ShowtimeAdapter.ShowtimeViewHolder> {

    private List<Showtime> showtimeList;
    private int selectedPosition = -1;
    private OnShowtimeClickListener listener;

    public interface OnShowtimeClickListener {
        void onShowtimeClick(Showtime showtime);
    }

    public ShowtimeAdapter(List<Showtime> showtimeList, OnShowtimeClickListener listener) {
        this.showtimeList = showtimeList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ShowtimeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemShowtimeBinding binding = ItemShowtimeBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ShowtimeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ShowtimeViewHolder holder, int position) {
        Showtime showtime = showtimeList.get(position);
        holder.binding.tvTheater.setText(showtime.getTheaterName() != null ? showtime.getTheaterName() : "");
        holder.binding.tvTime.setText(showtime.getTime() != null ? showtime.getTime() : "");
        holder.binding.tvDate.setText(showtime.getDate() != null ? showtime.getDate() : "");

        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        holder.binding.tvPrice.setText(fmt.format(showtime.getPrice()) + " VND");

        holder.itemView.setSelected(selectedPosition == position);
        holder.itemView.setOnClickListener(v -> {
            int prev = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(prev);
            notifyItemChanged(selectedPosition);
            listener.onShowtimeClick(showtime);
        });
    }

    @Override
    public int getItemCount() { return showtimeList.size(); }

    public Showtime getSelectedShowtime() {
        if (selectedPosition >= 0 && selectedPosition < showtimeList.size()) {
            return showtimeList.get(selectedPosition);
        }
        return null;
    }

    static class ShowtimeViewHolder extends RecyclerView.ViewHolder {
        ItemShowtimeBinding binding;
        ShowtimeViewHolder(ItemShowtimeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
