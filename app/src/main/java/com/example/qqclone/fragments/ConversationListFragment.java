package com.example.qqclone.fragments;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.example.qqclone.R;
import com.example.qqclone.adapters.ConversationAdapter;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.Message;
import com.example.qqclone.db.MessageDao;
import com.example.qqclone.db.UserDao;

import java.util.ArrayList;
import java.util.List;

public class ConversationListFragment extends Fragment {
    private static final String ARG_USERID = "userId";
    private long userId;
    private RecyclerView rv;
    private ConversationAdapter adapter;

    public interface OnConversationSelectedListener {
        void onConversationSelected(long conversationId, long otherUserId);
    }

    public static ConversationListFragment newInstance(long userId) {
        ConversationListFragment f = new ConversationListFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_USERID, userId);
        f.setArguments(b);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        if (getArguments()!=null) userId = getArguments().getLong(ARG_USERID);
        View v = inflater.inflate(R.layout.fragment_conversation_list, container, false);
        rv = v.findViewById(R.id.rv_conversations);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ConversationAdapter(new ArrayList<>(), (conversationId, otherUserId) -> {
            ((OnConversationSelectedListener)getActivity()).onConversationSelected(conversationId, otherUserId);
        });

        // 设置长按监听器用于清空聊天记录
        adapter.setOnLongClickListener(item -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("清空聊天记录")
                    .setMessage("确定要清空与 " + item.otherName + " 的所有聊天记录吗？此操作不可恢复。")
                    .setPositiveButton("清空", (dialog, which) -> {
                        AppDatabase db = AppDatabase.getInstance(requireContext());
                        MessageDao messageDao = db.messageDao();
                        java.util.List<Message> allMessages = messageDao.getMessagesForConversation(item.conversationId);
                        for (Message msg : allMessages) {
                            messageDao.delete(msg);
                        }
                        loadConversations(); // 重新加载会话列表
                        Toast.makeText(requireContext(), "聊天记录已清空", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
        rv.setAdapter(adapter);
        loadConversations();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadConversations();
    }

    private void loadConversations() {
        AppDatabase db = AppDatabase.getInstance(requireContext());
        MessageDao md = db.messageDao();
        List<Long> convIds = md.getConversationIdsForUser(userId);
        List<ConversationAdapter.ConversationItem> items = new ArrayList<>();
        UserDao ud = db.userDao();
        for (Long cid : convIds) {
            List<Message> msgs = md.getMessagesForConversation(cid);
            if (msgs.isEmpty()) continue;
            Message recent = msgs.get(msgs.size()-1);
            long other = (recent.fromUserId == userId) ? recent.toUserId : recent.fromUserId;
            com.example.qqclone.db.User otherUser = ud.findById(other);
            String otherName = otherUser != null ? otherUser.account : ("user" + other);
            String avatar = otherUser != null ? otherUser.avatarUri : null;
            String preview;
            if (recent.type == 0) {
                preview = recent.content;
            } else if (recent.type == 1) {
                preview = "[图片]";
            } else if (recent.type == 2) {
                preview = "[视频]";
            } else if (recent.type == 3) {
                preview = "[文件]";
            } else {
                preview = recent.content;
            }
            items.add(new ConversationAdapter.ConversationItem(cid, other, otherName, avatar, preview, recent.timestamp));
        }
        adapter.update(items);
    }
}
