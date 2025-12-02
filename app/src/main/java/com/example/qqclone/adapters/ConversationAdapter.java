package com.example.qqclone.adapters;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.qqclone.R;
import com.example.qqclone.utils.ImageUtil;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.VH> {
    public static class ConversationItem {
        public long conversationId;
        public long otherUserId;
        public String otherName;
        public String otherAvatar;
        public String lastText;
        public long timestamp;

        public ConversationItem(long convId, long other, String name, String avatar, String lastText, long t) {
            this.conversationId = convId;
            this.otherUserId = other;
            this.otherName = name;
            this.otherAvatar = avatar;
            this.lastText = lastText;
            this.timestamp = t;
        }
    }

    public interface OnClick { void onClick(long convId, long otherUserId); }
    public interface OnLongClick { void onLongClick(ConversationItem item); }

    private List<ConversationItem> items;
    private final OnClick listener;
    private OnLongClick longClickListener;

    public ConversationAdapter(List<ConversationItem> items, OnClick listener) {
        this.items = items;
        this.listener = listener;
    }

    public void setOnLongClickListener(OnLongClick longClickListener) {
        this.longClickListener = longClickListener;
    }

    public void update(List<ConversationItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(VH holder, int position) {
        ConversationItem it = items.get(position);
        holder.tvName.setText(it.otherName);
        holder.tvLast.setText(it.lastText);
        holder.tvTime.setText(new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(it.timestamp));
        if (it.otherAvatar != null && !it.otherAvatar.isEmpty()) {
            try {
                if (ImageUtil.isInternalFilePath(it.otherAvatar)) {
                    // 内部存储文件路径
                    holder.ivAvatar.setImageURI(Uri.fromFile(new java.io.File(it.otherAvatar)));
                } else {
                    // 旧的content:// URI，尝试加载但可能失败
                    holder.ivAvatar.setImageURI(Uri.parse(it.otherAvatar));
                }
            } catch (SecurityException | IllegalArgumentException e) {
                // 如果无法加载头像（权限问题或无效URI），使用默认头像
                holder.ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
            }
        } else {
            holder.ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
        }
        holder.itemView.setOnClickListener(v -> listener.onClick(it.conversationId, it.otherUserId));

        if (longClickListener != null) {
            holder.itemView.setOnLongClickListener(v -> {
                longClickListener.onLongClick(it);
                return true;
            });
        }
    }

    @Override
    public int getItemCount() { return items == null ? 0 : items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvLast, tvTime;
        ImageView ivAvatar;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tv_name);
            tvLast = v.findViewById(R.id.tv_last);
            tvTime = v.findViewById(R.id.tv_time);
            ivAvatar = v.findViewById(R.id.iv_avatar);
        }
    }
}
