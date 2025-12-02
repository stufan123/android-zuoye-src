package com.example.qqclone.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.URLSpan;
import android.text.util.Linkify;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qqclone.R;
import com.example.qqclone.db.Message;
import com.example.qqclone.db.User;
import com.example.qqclone.utils.ImageUtil;

import java.util.List;

public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.VH> {
    private List<Message> messages;
    private long currentUserId;
    private java.util.Map<Long, User> userMap;
    private OnMessageDeleteListener deleteListener;
    private boolean isMultiSelectMode = false;
    private java.util.Set<Long> selectedMessageIds = new java.util.HashSet<>();
    private OnSelectionChangedListener selectionListener;

    public ChatMessageAdapter(List<Message> messages, long currentUserId, java.util.Map<Long, User> userMap) {
        this.messages = messages;
        this.currentUserId = currentUserId;
        this.userMap = userMap;
    }

    public interface OnMessageDeleteListener {
        void onMessageDelete(Message message);
    }

    public interface OnSelectionChangedListener {
        void onSelectionChanged(int selectedCount);
    }

    public void setOnMessageDeleteListener(OnMessageDeleteListener listener) {
        this.deleteListener = listener;
    }

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionListener = listener;
    }

    public void setMultiSelectMode(boolean multiSelectMode) {
        this.isMultiSelectMode = multiSelectMode;
        if (!multiSelectMode) {
            selectedMessageIds.clear();
        }
        notifyDataSetChanged();
    }

    public boolean isMultiSelectMode() {
        return isMultiSelectMode;
    }

    public boolean isSelected(long messageId) {
        return selectedMessageIds.contains(messageId);
    }

    public void toggleSelection(long messageId) {
        if (selectedMessageIds.contains(messageId)) {
            selectedMessageIds.remove(messageId);
        } else {
            selectedMessageIds.add(messageId);
        }
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(selectedMessageIds.size());
        }
        notifyDataSetChanged();
    }

    public void selectAll() {
        selectedMessageIds.clear();
        for (Message msg : messages) {
            selectedMessageIds.add(msg.id);
        }
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(selectedMessageIds.size());
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectedMessageIds.clear();
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(0);
        }
        notifyDataSetChanged();
    }

    public java.util.List<Message> getSelectedMessages() {
        java.util.List<Message> selected = new java.util.ArrayList<>();
        for (Message msg : messages) {
            if (selectedMessageIds.contains(msg.id)) {
                selected.add(msg);
            }
        }
        return selected;
    }

    public void update(List<Message> list) {
        this.messages = list;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).fromUserId == currentUserId ? 1 : 0;
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        int layout = viewType == 1 ? R.layout.item_chat_right : R.layout.item_chat_left;
        View v = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(VH holder, int position) {
        Message m = messages.get(position);

        // 设置头像
        User sender = userMap.get(m.fromUserId);
        if (sender != null && sender.avatarUri != null && !sender.avatarUri.isEmpty()) {
            try {
                if (ImageUtil.isInternalFilePath(sender.avatarUri)) {
                    holder.ivAvatar.setImageURI(android.net.Uri.fromFile(new java.io.File(sender.avatarUri)));
                } else {
                    holder.ivAvatar.setImageURI(android.net.Uri.parse(sender.avatarUri));
                }
            } catch (Exception e) {
                holder.ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
            }
        } else {
            holder.ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
        }

        // 设置点击和长按监听器
        if (isMultiSelectMode) {
            // 多选模式：点击切换选择状态
            holder.itemView.setOnClickListener(v -> {
                if (m.fromUserId == currentUserId) { // 只允许选择自己的消息
                    toggleSelection(m.id);
                } else {
                    Toast.makeText(v.getContext(), "只能选择自己的消息", Toast.LENGTH_SHORT).show();
                }
            });
            holder.itemView.setOnLongClickListener(null);
        } else {
            // 正常模式：长按删除（只对自己发的消息）
            holder.itemView.setOnLongClickListener(v -> {
                Log.d("ChatMessageAdapter", "Long click triggered on message from user: " + m.fromUserId + ", current user: " + currentUserId + ", deleteListener: " + (deleteListener != null ? "not null" : "null"));
                if (m.fromUserId == currentUserId && deleteListener != null) {
                    Log.d("ChatMessageAdapter", "Deleting message: " + m.id);
                    // 提供触觉反馈
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    deleteListener.onMessageDelete(m);
                    return true; // 消费事件，防止触发其他点击事件
                } else if (m.fromUserId != currentUserId) {
                    Log.d("ChatMessageAdapter", "Cannot delete message: not own message");
                    Toast.makeText(v.getContext(), "只能删除自己的消息", Toast.LENGTH_SHORT).show();
                    return true; // 消费事件，避免其他处理
                } else if (deleteListener == null) {
                    Log.d("ChatMessageAdapter", "Cannot delete message: deleteListener is null");
                    Toast.makeText(v.getContext(), "删除功能不可用", Toast.LENGTH_SHORT).show();
                    return true; // 消费事件
                }
                return false; // 不消费事件，让系统处理
            });

            // 正常模式下的点击监听器
            holder.itemView.setOnClickListener(v -> {
                Log.d("ChatMessageAdapter", "Normal click on message from user: " + m.fromUserId);
                // 普通点击不做任何处理，让具体的点击事件处理
            });
        }

        // 设置选择状态的视觉反馈
        if (isMultiSelectMode && selectedMessageIds.contains(m.id)) {
            holder.itemView.setBackgroundColor(android.graphics.Color.parseColor("#E3F2FD"));
        } else {
            holder.itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        }

        if (m.type == 0) {
            holder.tvText.setVisibility(View.VISIBLE);
            holder.ivThumb.setVisibility(View.GONE);
            setTextWithLinks(holder.tvText, m.content);
        } else if (m.type == 3) {
            // 文件消息
            holder.tvText.setVisibility(View.VISIBLE);
            holder.ivThumb.setVisibility(View.GONE);
            // 显示文件名或"文件"文本
            String fileName = getFileName(m.content);
            holder.tvText.setText("📎 " + (fileName != null ? fileName : "文件"));
            holder.tvText.setOnClickListener(v -> openFile(v, m));
        } else {
            holder.tvText.setVisibility(View.GONE);
            holder.ivThumb.setVisibility(View.VISIBLE);
            try {
                if (m.type == 2) { // 视频消息
                    // 为视频生成首帧缩略图
                    Bitmap thumbnail = getVideoThumbnail(m.content);
                    if (thumbnail != null) {
                        holder.ivThumb.setImageBitmap(thumbnail);
                    } else {
                        holder.ivThumb.setImageResource(R.drawable.ic_video);
                    }
                } else { // 图片消息
                    if (ImageUtil.isInternalFilePath(m.content)) {
                        // 内部存储文件路径
                        holder.ivThumb.setImageURI(Uri.fromFile(new java.io.File(m.content)));
                    } else {
                        // 旧的content:// URI，尝试加载但可能失败
                        holder.ivThumb.setImageURI(Uri.parse(m.content));
                    }
                }
            } catch (SecurityException | IllegalArgumentException e) {
                // 如果无法加载媒体文件，使用默认图标
                holder.ivThumb.setImageResource(m.type == 2 ? R.drawable.ic_video : R.drawable.ic_image);
            }
            holder.ivThumb.setOnClickListener(v -> openMediaFile(v, m));
        }
    }

    @Override
    public int getItemCount() { return messages == null ? 0 : messages.size(); }

    private void openFile(View view, Message message) {
        try {
            if (ImageUtil.isInternalFilePath(message.content)) {
                // 本地文件：检查是否为当前用户发送的文件
                if (message.fromUserId == currentUserId) {
                    // 自己发送的文件，可以直接打开
                    Uri fileUri = ImageUtil.getUriForInternalFile(view.getContext(), message.content);
                    if (fileUri != null) {
                        String mimeType = ImageUtil.getMimeType(message.content);
                        Intent intent = new Intent(Intent.ACTION_VIEW);
                        intent.setDataAndType(fileUri, mimeType);
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        view.getContext().startActivity(intent);
                    } else {
                        throw new Exception("无法创建文件URI");
                    }
                } else {
                    // 其他用户发送的文件：在演示模式下模拟下载
                    showDownloadProgress(view.getContext(), message);
                }
            } else {
                // 网络文件：尝试在浏览器中打开
                Toast.makeText(view.getContext(), "尝试打开文件链接", Toast.LENGTH_SHORT).show();
                try {
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(message.content));
                    view.getContext().startActivity(browserIntent);
                } catch (Exception browserException) {
                    Log.e("ChatMessageAdapter", "无法打开浏览器", browserException);
                    Toast.makeText(view.getContext(), "无法打开文件链接", Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Log.e("ChatMessageAdapter", "Failed to open file: " + message.content, e);
            Toast.makeText(view.getContext(), "无法打开文件: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openMediaFile(View view, Message message) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            if (ImageUtil.isInternalFilePath(message.content)) {
                Uri fileUri = ImageUtil.getUriForInternalFile(view.getContext(), message.content);
                if (fileUri != null) {
                    String mimeType = ImageUtil.getMimeType(message.content);
                    intent.setDataAndType(fileUri, mimeType);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } else {
                    throw new Exception("无法创建文件URI");
                }
            } else {
                String mimeType = message.type == 1 ? "image/*" : "video/*";
                intent.setDataAndType(Uri.parse(message.content), mimeType);
            }
            view.getContext().startActivity(intent);
        } catch (Exception e) {
            Log.e("ChatMessageAdapter", "Failed to open media: " + message.content, e);
            Toast.makeText(view.getContext(), "无法打开媒体文件: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showDownloadProgress(Context context, Message message) {
        android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(context);
        progressDialog.setTitle("文件下载");
        progressDialog.setMessage("正在下载: " + getFileName(message.content));
        progressDialog.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        progressDialog.setMax(100);
        progressDialog.setCancelable(false);
        progressDialog.show();

        // 模拟下载进度
        new Thread(() -> {
            try {
                for (int i = 0; i <= 100; i += 10) {
                    final int progress = i;
                    Thread.sleep(200); // 模拟网络延迟
                    ((android.app.Activity) context).runOnUiThread(() -> {
                        progressDialog.setProgress(progress);
                    });
                }
                ((android.app.Activity) context).runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(context, "演示模式：文件下载完成", Toast.LENGTH_SHORT).show();
                });
            } catch (InterruptedException e) {
                ((android.app.Activity) context).runOnUiThread(() -> {
                    progressDialog.dismiss();
                    Toast.makeText(context, "下载被取消", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private String getFileName(String filePath) {
        if (filePath == null) return null;
        int lastSlash = filePath.lastIndexOf('/');
        if (lastSlash >= 0 && lastSlash < filePath.length() - 1) {
            return filePath.substring(lastSlash + 1);
        }
        return null;
    }

    private Bitmap getVideoThumbnail(String videoPath) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            if (ImageUtil.isInternalFilePath(videoPath)) {
                retriever.setDataSource(videoPath);
            } else {
                retriever.setDataSource(videoPath, new java.util.HashMap<String, String>());
            }
            // 获取第1秒的帧作为缩略图
            Bitmap bitmap = retriever.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (bitmap != null) {
                // 缩放到合适大小
                int width = bitmap.getWidth();
                int height = bitmap.getHeight();
                float scale = Math.min(120f / width, 80f / height);
                if (scale < 1) {
                    android.graphics.Matrix matrix = new android.graphics.Matrix();
                    matrix.postScale(scale, scale);
                    bitmap = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
                }
            }
            return bitmap;
        } catch (Exception e) {
            Log.e("ChatMessageAdapter", "Failed to get video thumbnail: " + videoPath, e);
            return null;
        } finally {
            try {
                retriever.release();
            } catch (Exception e) {
                // Ignore
            }
        }
    }

    private void setTextWithLinks(TextView textView, String text) {
        SpannableString spannableString = new SpannableString(text);
        Linkify.addLinks(spannableString, Linkify.WEB_URLS);

        // 替换默认URL spans为自定义点击处理
        URLSpan[] urlSpans = spannableString.getSpans(0, spannableString.length(), URLSpan.class);
        for (URLSpan urlSpan : urlSpans) {
            int start = spannableString.getSpanStart(urlSpan);
            int end = spannableString.getSpanEnd(urlSpan);
            spannableString.removeSpan(urlSpan);

            spannableString.setSpan(new ClickableSpan() {
                @Override
                public void onClick(View widget) {
                    String url = urlSpan.getURL();
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        url = "http://" + url;
                    }
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    try {
                        widget.getContext().startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(widget.getContext(), "无法打开链接", Toast.LENGTH_SHORT).show();
                    }
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        textView.setText(spannableString);
        textView.setMovementMethod(LinkMovementMethod.getInstance());
        textView.setLinksClickable(true);
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvText;
        ImageView ivThumb;
        ImageView ivAvatar;
        VH(View v) {
            super(v);
            tvText = v.findViewById(R.id.tv_msg_text);
            ivThumb = v.findViewById(R.id.iv_msg_thumb);
            ivAvatar = v.findViewById(R.id.iv_msg_avatar);
        }
    }
}
