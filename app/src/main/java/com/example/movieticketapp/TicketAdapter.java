package com.example.movieticketapp;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.movieticketapp.databinding.ItemTicketBinding;

import java.util.List;

public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.TicketViewHolder> {

    private List<Ticket> ticketList;

    public TicketAdapter(List<Ticket> ticketList) {
        this.ticketList = ticketList;
    }

    @NonNull
    @Override
    public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTicketBinding binding = ItemTicketBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TicketViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
        Ticket ticket = ticketList.get(position);
        holder.binding.tvTicketMovie.setText(ticket.getMovieTitle());
        holder.binding.tvTicketTheater.setText(ticket.getTheaterName());
        holder.binding.tvTicketTime.setText(ticket.getTime());
        holder.binding.tvTicketPrice.setText(String.format("%,.0f VND", ticket.getTotalPrice()));
        
        if (ticket.getSeats() != null) {
            holder.binding.tvTicketSeats.setText("Seats: " + String.join(", ", ticket.getSeats()));
        }
    }

    @Override
    public int getItemCount() {
        return ticketList.size();
    }

    static class TicketViewHolder extends RecyclerView.ViewHolder {
        ItemTicketBinding binding;
        TicketViewHolder(ItemTicketBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}