package com.example.qqclone.fragments;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qqclone.R;
import com.example.qqclone.adapters.ChatMessageAdapter;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.Message;
import com.example.qqclone.db.MessageDao;
import com.example.qqclone.db.User;
import com.example.qqclone.utils.ImageUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatFragment extends Fragment {
    private static final String ARG_CONV = "conversationId";
    private static final String ARG_USER = "currentUserId";
    private static final String ARG_OTHER = "otherUserId";
    private static final int REQ_PERMISSION_IMAGE = 3001;
    private static final int REQ_PERMISSION_VIDEO = 3002;

    private long conversationId;
    private long currentUserId;
    private long otherUserId;

    private RecyclerView rv;
    private ChatMessageAdapter adapter;
    private EditText etMessage;
    private ImageButton btnSend, btnPickImage, btnPickVideo;
    private ImageView ivHeaderAvatar;
    private TextView tvHeaderName;
    private com.google.android.material.floatingactionbutton.FloatingActionButton fabMultiSelect;

    public static ChatFragment newInstance(long conversationId, long currentUserId, long otherUserId) {
        ChatFragment f = new ChatFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_CONV, conversationId);
        b.putLong(ARG_USER, currentUserId);
        b.putLong(ARG_OTHER, otherUserId);
        f.setArguments(b);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        if (getArguments()!=null) {
            conversationId = getArguments().getLong(ARG_CONV, -1);
            currentUserId = getArguments().getLong(ARG_USER, -1);
            otherUserId = getArguments().getLong(ARG_OTHER, -1);
        }
        View v = inflater.inflate(R.layout.fragment_chat, container, false);
        rv = v.findViewById(R.id.rv_chat);
        etMessage = v.findViewById(R.id.et_chat);
        btnSend = v.findViewById(R.id.btn_send);
        btnPickImage = v.findViewById(R.id.btn_pick_image);
        btnPickVideo = v.findViewById(R.id.btn_pick_video);
        ImageButton btnPickFile = v.findViewById(R.id.btn_pick_file);
        ivHeaderAvatar = v.findViewById(R.id.iv_header_avatar);
        tvHeaderName = v.findViewById(R.id.tv_header_name);
        ImageButton btnBack = v.findViewById(R.id.btn_back);
        fabMultiSelect = v.findViewById(R.id.fab_multiselect);

        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        layoutManager.setStackFromEnd(false); // 新消息显示在底部，但列表从上往下填充
        rv.setLayoutManager(layoutManager);

        // 准备用户信息
        java.util.Map<Long, com.example.qqclone.db.User> userMap = new java.util.HashMap<>();
        com.example.qqclone.db.AppDatabase db = com.example.qqclone.db.AppDatabase.getInstance(requireContext());
        com.example.qqclone.db.User currentUser = db.userDao().findById(currentUserId);
        com.example.qqclone.db.User otherUser = db.userDao().findById(otherUserId);
        if (currentUser != null) userMap.put(currentUserId, currentUser);
        if (otherUser != null) userMap.put(otherUserId, otherUser);

        adapter = new ChatMessageAdapter(new ArrayList<>(), currentUserId, userMap);
        adapter.setOnMessageDeleteListener(message -> {
            // 删除消息
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("删除消息")
                    .setMessage("确定要删除这条消息吗？")
                    .setPositiveButton("删除", (dialog, which) -> {
                        AppDatabase.getInstance(requireContext()).messageDao().delete(message);
                        loadMessages();
                        Toast.makeText(requireContext(), "消息已删除", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });

        // 设置多选监听器
        adapter.setOnSelectionChangedListener(selectedCount -> {
            updateFabVisibility(selectedCount);
        });
        rv.setAdapter(adapter);

        btnBack.setOnClickListener(view -> {
            requireActivity().getSupportFragmentManager().popBackStack();
            // 返回时显示主界面的菜单按钮
            if (requireActivity() instanceof com.example.qqclone.activities.MainActivity) {
                com.example.qqclone.activities.MainActivity mainActivity = (com.example.qqclone.activities.MainActivity) requireActivity();
                mainActivity.showMenuButton();
            }
        });
        refreshHeader();
        loadMessages();

        btnSend.setOnClickListener(view -> {
            String txt = etMessage.getText().toString().trim();
            if (TextUtils.isEmpty(txt)) return;
            Message m = new Message(conversationId, currentUserId, otherUserId, 0, txt, System.currentTimeMillis());
            MessageDao md = AppDatabase.getInstance(requireContext()).messageDao();
            md.insert(m);
            etMessage.setText("");
            loadMessages(); // loadMessages() 会自动滚动到底部
        });

        btnPickImage.setOnClickListener(view -> handleMediaPick(true));
        btnPickVideo.setOnClickListener(view -> handleMediaPick(false));
        btnPickFile.setOnClickListener(view -> ImageUtil.pickFile(this));

        // 悬浮按钮：显示选项菜单
        fabMultiSelect.setOnClickListener(view -> showOptionsMenu());

        // 使悬浮按钮可拖动
        makeFabDraggable();

        return v;
    }

    private void refreshHeader() {
        User other = AppDatabase.getInstance(requireContext()).userDao().findById(otherUserId);
        if (other != null) {
            tvHeaderName.setText(other.account);
            if (other.avatarUri != null && !other.avatarUri.isEmpty()) {
                try {
                    if (ImageUtil.isInternalFilePath(other.avatarUri)) {
                        // 内部存储文件路径
                        ivHeaderAvatar.setImageURI(Uri.fromFile(new java.io.File(other.avatarUri)));
                    } else {
                        // 旧的content:// URI，尝试加载但可能失败
                        ivHeaderAvatar.setImageURI(Uri.parse(other.avatarUri));
                    }
                } catch (SecurityException | IllegalArgumentException e) {
                    ivHeaderAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
                }
            } else {
                ivHeaderAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
            }
        } else {
            tvHeaderName.setText("用户" + otherUserId);
            ivHeaderAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
        }
    }

    private void loadMessages() {
        if (conversationId <= 0) {
            adapter.update(Collections.emptyList());
            return;
        }
        MessageDao md = AppDatabase.getInstance(requireContext()).messageDao();
        List<Message> list = md.getMessagesForConversation(conversationId);
        adapter.update(list);
        // 自动滚动到最新消息（最底部）
        rv.post(() -> {
            if (adapter.getItemCount() > 0) {
                rv.scrollToPosition(adapter.getItemCount() - 1);
            }
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data){
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;

        int type;
        if (requestCode == ImageUtil.REQ_PICK_IMAGE) {
            type = 1;
        } else if (requestCode == ImageUtil.REQ_PICK_VIDEO) {
            type = 2;
        } else if (requestCode == ImageUtil.REQ_PICK_FILE) {
            type = 3;
        } else {
            return;
        }

        if (type == 3) {
            // 文件类型：复制到本地存储，保持本地文件路径供下载使用
            String internalPath = ImageUtil.copyFileToInternalStorage(requireContext(), uri, "files");
            if (internalPath != null) {
                // 保存本地文件消息（在演示应用中，保持本地路径）
                Message fileMessage = new Message(conversationId, currentUserId, otherUserId, type, internalPath, System.currentTimeMillis());
                AppDatabase.getInstance(requireContext()).messageDao().insert(fileMessage);
                loadMessages(); // loadMessages() 会自动滚动到底部

                // 演示模式：文件已保存到本地，无需上传
                Toast.makeText(requireContext(), "文件已保存到本地存储", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "文件复制失败", Toast.LENGTH_SHORT).show();
            }
        } else {
            // 图片和视频：直接复制到本地存储
            String subDir = (type == 1) ? "images" : "videos";
            String internalPath = ImageUtil.copyFileToInternalStorage(requireContext(), uri, subDir);
            if (internalPath != null) {
                Message m = new Message(conversationId, currentUserId, otherUserId, type, internalPath, System.currentTimeMillis());
                AppDatabase.getInstance(requireContext()).messageDao().insert(m);
                loadMessages(); // loadMessages() 会自动滚动到底部
            } else {
                Toast.makeText(requireContext(), "媒体文件复制失败", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleMediaPick(boolean isImage) {
        if (hasMediaPermission(isImage)) {
            if (isImage) {
                ImageUtil.pickImage(this);
            } else {
                ImageUtil.pickVideo(this);
            }
        } else {
            requestPermissions(new String[]{getMediaPermission(isImage)}, isImage ? REQ_PERMISSION_IMAGE : REQ_PERMISSION_VIDEO);
        }
    }

    private boolean hasMediaPermission(boolean isImage) {
        return ContextCompat.checkSelfPermission(requireContext(), getMediaPermission(isImage)) == PackageManager.PERMISSION_GRANTED;
    }

    private String getMediaPermission(boolean isImage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return isImage ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_MEDIA_VIDEO;
        }
        return Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length == 0) return;
        if (requestCode == REQ_PERMISSION_IMAGE) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                ImageUtil.pickImage(this);
            } else {
                Toast.makeText(requireContext(), "未授予读取图片权限", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_PERMISSION_VIDEO) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                ImageUtil.pickVideo(this);
            } else {
                Toast.makeText(requireContext(), "未授予读取视频权限", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateFabVisibility(int selectedCount) {
        if (adapter.isMultiSelectMode()) {
            fabMultiSelect.setImageResource(selectedCount > 0 ? android.R.drawable.ic_menu_delete : android.R.drawable.ic_menu_close_clear_cancel);
            fabMultiSelect.setVisibility(View.VISIBLE);
        } else {
            fabMultiSelect.setVisibility(View.VISIBLE);
            fabMultiSelect.setImageResource(R.drawable.ic_more);
        }
    }

    private void showOptionsMenu() {
        if (adapter.isMultiSelectMode()) {
            // 在多选模式下，退出多选模式并删除选中消息
            java.util.List<Message> selectedMessages = adapter.getSelectedMessages();
            if (!selectedMessages.isEmpty()) {
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("批量删除消息")
                        .setMessage("确定要删除选中的 " + selectedMessages.size() + " 条消息吗？")
                        .setPositiveButton("删除", (dialog, which) -> {
                            AppDatabase tempDb = AppDatabase.getInstance(requireContext());
                            for (Message msg : selectedMessages) {
                                tempDb.messageDao().delete(msg);
                            }
                            adapter.setMultiSelectMode(false);
                            loadMessages();
                            Toast.makeText(requireContext(), "已删除 " + selectedMessages.size() + " 条消息", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            } else {
                adapter.setMultiSelectMode(false);
                updateFabVisibility(0);
            }
            return;
        }

        // 显示选项菜单
        String[] options = {"多选删除", "清空聊天记录"};
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("选择操作")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: // 多选删除
                            adapter.setMultiSelectMode(true);
                            updateFabVisibility(0);
                            break;
                        case 1: // 清空聊天记录
                            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                    .setTitle("清空聊天记录")
                                    .setMessage("确定要清空与 " + tvHeaderName.getText() + " 的所有聊天记录吗？此操作不可恢复。")
                                    .setPositiveButton("清空", (confirmDialog, confirmWhich) -> {
                                        // 清空当前对话的所有消息
                                        AppDatabase tempDb = AppDatabase.getInstance(requireContext());
                                        MessageDao messageDao = tempDb.messageDao();
                                        java.util.List<Message> allMessages = messageDao.getMessagesForConversation(conversationId);
                                        for (Message msg : allMessages) {
                                            messageDao.delete(msg);
                                        }
                                        loadMessages();
                                        Toast.makeText(requireContext(), "聊天记录已清空", Toast.LENGTH_SHORT).show();
                                    })
                                    .setNegativeButton("取消", null)
                                    .show();
                            break;
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void makeFabDraggable() {
        fabMultiSelect.setOnTouchListener(new View.OnTouchListener() {
            private int lastX, lastY;
            private int offsetX, offsetY;
            private boolean isDragging = false;

            @Override
            public boolean onTouch(View v, android.view.MotionEvent event) {
                int action = event.getAction();
                switch (action) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        lastX = (int) event.getRawX();
                        lastY = (int) event.getRawY();
                        offsetX = lastX - (int) v.getX();
                        offsetY = lastY - (int) v.getY();
                        isDragging = false;
                        break;

                    case android.view.MotionEvent.ACTION_MOVE:
                        int currentX = (int) event.getRawX();
                        int currentY = (int) event.getRawY();
                        int deltaX = currentX - lastX;
                        int deltaY = currentY - lastY;

                        // 如果移动距离超过阈值，则认为是拖动
                        if (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10) {
                            isDragging = true;
                        }

                        if (isDragging) {
                            int newX = currentX - offsetX;
                            int newY = currentY - offsetY;

                            // 限制拖动范围在屏幕内
                            newX = Math.max(0, Math.min(newX, getView().getWidth() - v.getWidth()));
                            newY = Math.max(0, Math.min(newY, getView().getHeight() - v.getHeight()));

                            v.setX(newX);
                            v.setY(newY);

                            lastX = currentX;
                            lastY = currentY;
                        }
                        break;

                    case android.view.MotionEvent.ACTION_UP:
                        if (!isDragging) {
                            // 如果不是拖动，则执行点击事件
                            v.performClick();
                        }
                        isDragging = false;
                        break;
                }
                return true;
            }
        });
    }
}
