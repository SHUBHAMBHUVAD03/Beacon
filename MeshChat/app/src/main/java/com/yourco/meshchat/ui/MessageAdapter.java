package com.yourco.meshchat.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.yourco.meshchat.R;
import com.yourco.meshchat.data.MessageEntity;

import java.util.ArrayList;
import java.util.List;

/** Renders the chat history in the RecyclerView. */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {

    private final List<MessageEntity> items = new ArrayList<>();

    public void submit(List<MessageEntity> messages) {
        items.clear();
        items.addAll(messages);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MessageEntity m = items.get(position);
        holder.sender.setText(m.mine ? "You" : m.senderName);
        holder.body.setText(m.body);
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView sender;
        final TextView body;
        VH(@NonNull View itemView) {
            super(itemView);
            sender = itemView.findViewById(R.id.sender);
            body = itemView.findViewById(R.id.body);
        }
    }
}
