package com.example.qqclone.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.FragmentManager;

import com.example.qqclone.R;
import com.example.qqclone.fragments.ChatFragment;
import com.example.qqclone.fragments.ContactListFragment;
import com.example.qqclone.fragments.ConversationListFragment;
import com.example.qqclone.fragments.LeftNavFragment;

public class MainActivity extends AppCompatActivity implements
        LeftNavFragment.NavListener,
        ConversationListFragment.OnConversationSelectedListener,
        ContactListFragment.OnContactSelectedListener {

    private long currentUserId;
    private DrawerLayout drawerLayout;
    private ImageButton btnMenu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        currentUserId = getIntent().getLongExtra("userId", -1);

        // 确保有有效的用户ID
        if (currentUserId == -1) {
            // 如果没有有效的用户ID，返回到登录页面
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // 初始化 DrawerLayout 和菜单按钮
        drawerLayout = findViewById(R.id.drawer_layout);
        btnMenu = findViewById(R.id.btn_menu);
        btnMenu.setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(findViewById(R.id.left_container))) {
                drawerLayout.closeDrawer(findViewById(R.id.left_container));
            } else {
                drawerLayout.openDrawer(findViewById(R.id.left_container));
            }
        });

        FragmentManager fm = getSupportFragmentManager();
        // 清除之前的fragment状态，避免用户切换时的残留状态
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

        fm.beginTransaction()
                .replace(R.id.left_container, LeftNavFragment.newInstance(currentUserId))
                .commit();

        showConversationList();
    }

    @Override
    public void onNavSelected(int navId) {
        switch (navId) {
            case LeftNavFragment.NAV_CHATS:
                clearContentBackStack();
                showConversationList();
                break;
            case LeftNavFragment.NAV_CONTACTS:
                clearContentBackStack();
                showContactList();
                break;
            case LeftNavFragment.NAV_PROFILE:
                Intent profileIntent = new Intent(this, ProfileActivity.class);
                profileIntent.putExtra("userId", currentUserId);
                startActivity(profileIntent);
                break;
            case LeftNavFragment.NAV_LOGOUT:
                // 只清除当前登录状态，保留记住密码设置
                // 不调用clear()，直接跳转到登录页面
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                break;
        }
    }

    @Override
    public void onConversationSelected(long conversationId, long otherUserId) {
        openChat(conversationId, otherUserId);
    }

    @Override
    public void onContactSelected(long contactId) {
        long conversationId = generateConversationId(currentUserId, contactId);
        openChat(conversationId, contactId);
    }

    private void showConversationList() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_container, ConversationListFragment.newInstance(currentUserId))
                .commit();

        // 返回主界面时显示菜单按钮
        if (btnMenu != null) {
            btnMenu.setVisibility(android.view.View.VISIBLE);
        }
    }

    private void showContactList() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_container, ContactListFragment.newInstance(currentUserId))
                .commit();

        // 返回主界面时显示菜单按钮
        if (btnMenu != null) {
            btnMenu.setVisibility(android.view.View.VISIBLE);
        }
    }

    private void openChat(long conversationId, long otherUserId) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_container, ChatFragment.newInstance(conversationId, currentUserId, otherUserId))
                .addToBackStack(null)
                .commit();

        // 在聊天界面隐藏菜单按钮
        if (btnMenu != null) {
            btnMenu.setVisibility(android.view.View.GONE);
        }
    }

    private void clearContentBackStack() {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
    }

    private long generateConversationId(long a, long b) {
        long s = Math.min(a, b);
        long l = Math.max(a, b);
        return s * 1000000000L + l;
    }

    public void showMenuButton() {
        if (btnMenu != null) {
            btnMenu.setVisibility(android.view.View.VISIBLE);
        }
    }
}
