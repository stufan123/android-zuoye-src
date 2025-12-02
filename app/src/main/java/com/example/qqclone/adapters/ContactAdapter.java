package com.example.qqclone.adapters;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.qqclone.R;
import com.example.qqclone.db.User;

import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.VH> {
    public interface OnClick { void onClick(long contactId); }
    private List<User> items;
    private final OnClick listener;

    public ContactAdapter(OnClick listener) {
        this.listener = listener;
    }

    public void update(List<User> users) {
        this.items = users;
        notifyDataSetChanged();
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(VH holder, int position) {
        User u = items.get(position);
        holder.tvName.setText(u.account);
        if (u.avatarUri != null && !u.avatarUri.isEmpty()) {
            holder.ivAvatar.setImageURI(Uri.parse(u.avatarUri));
        } else {
            holder.ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
        }
        holder.itemView.setOnClickListener(v -> listener.onClick(u.id));
    }

    @Override public int getItemCount() { return items == null ? 0 : items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName;
        ImageView ivAvatar;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tv_contact_name);
            ivAvatar = v.findViewById(R.id.iv_avatar);
        }
    }
}
