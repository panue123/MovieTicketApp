package com.example.movieticketapp;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.movieticketapp.databinding.ItemSeatBinding;

import java.util.ArrayList;
import java.util.List;

public class SeatAdapter extends RecyclerView.Adapter<SeatAdapter.SeatViewHolder> {

    public static final int STATE_AVAILABLE = 0;
    public static final int STATE_SELECTED = 1;
    public static final int STATE_BOOKED = 2;

    private List<String> seatLabels;
    private List<Integer> seatStates;
    private OnSeatChangeListener listener;

    public interface OnSeatChangeListener {
        void onSeatSelectionChanged(List<String> selectedSeats);
    }

    public SeatAdapter(List<String> seatLabels, List<String> bookedSeats, OnSeatChangeListener listener) {
        this.seatLabels = seatLabels;
        this.listener = listener;
        this.seatStates = new ArrayList<>();
        for (String label : seatLabels) {
            if (bookedSeats != null && bookedSeats.contains(label)) {
                seatStates.add(STATE_BOOKED);
            } else {
                seatStates.add(STATE_AVAILABLE);
            }
        }
    }

    @NonNull
    @Override
    public SeatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSeatBinding binding = ItemSeatBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SeatViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SeatViewHolder holder, int position) {
        String label = seatLabels.get(position);
        int state = seatStates.get(position);

        holder.binding.tvSeat.setText(label);

        switch (state) {
            case STATE_SELECTED:
                holder.binding.tvSeat.setBackgroundResource(R.drawable.bg_seat_selected);
                holder.binding.tvSeat.setTextColor(0xFF000000);
                break;
            case STATE_BOOKED:
                holder.binding.tvSeat.setBackgroundResource(R.drawable.bg_seat_booked);
                holder.binding.tvSeat.setTextColor(0xFF5A2A2A);
                break;
            default:
                holder.binding.tvSeat.setBackgroundResource(R.drawable.bg_seat_available);
                holder.binding.tvSeat.setTextColor(0xFF9E9EBE);
                break;
        }

        holder.itemView.setOnClickListener(v -> {
            if (state == STATE_BOOKED) return;
            int pos = holder.getAdapterPosition();
            if (seatStates.get(pos) == STATE_SELECTED) {
                seatStates.set(pos, STATE_AVAILABLE);
            } else {
                seatStates.set(pos, STATE_SELECTED);
            }
            notifyItemChanged(pos);
            listener.onSeatSelectionChanged(getSelectedSeats());
        });
    }

    @Override
    public int getItemCount() { return seatLabels.size(); }

    public List<String> getSelectedSeats() {
        List<String> selected = new ArrayList<>();
        for (int i = 0; i < seatLabels.size(); i++) {
            if (seatStates.get(i) == STATE_SELECTED) {
                selected.add(seatLabels.get(i));
            }
        }
        return selected;
    }

    static class SeatViewHolder extends RecyclerView.ViewHolder {
        ItemSeatBinding binding;
        SeatViewHolder(ItemSeatBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
