package com.example.qqclone.fragments;

import android.os.Bundle;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.qqclone.R;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.User;

public class LeftNavFragment extends Fragment {
    public static final int NAV_PROFILE = 1;
    public static final int NAV_CHATS = 2;
    public static final int NAV_CONTACTS = 3;
    public static final int NAV_LOGOUT = 4;

    public interface NavListener { void onNavSelected(int navId); }

    private NavListener mListener;
    private long userId;
    private ImageView ivAvatar;
    private LinearLayout btnChats;
    private LinearLayout btnContacts;
    private LinearLayout btnLogout;

    public static LeftNavFragment newInstance(long userId){
        LeftNavFragment f = new LeftNavFragment();
        Bundle b = new Bundle();
        b.putLong("userId", userId);
        f.setArguments(b);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState){
        View v = inflater.inflate(R.layout.fragment_left_nav, container, false);
        if (getArguments()!=null) userId = getArguments().getLong("userId", -1);
        mListener = (NavListener) getActivity();

        ivAvatar = v.findViewById(R.id.iv_avatar);
        btnChats = v.findViewById(R.id.btn_chats);
        btnContacts = v.findViewById(R.id.btn_contacts);
        btnLogout = v.findViewById(R.id.btn_logout);

        loadAvatar();

        ivAvatar.setOnClickListener(view -> mListener.onNavSelected(NAV_PROFILE));
        btnChats.setOnClickListener(view -> {
            setSelectedButton(btnChats);
            mListener.onNavSelected(NAV_CHATS);
        });
        btnContacts.setOnClickListener(view -> {
            setSelectedButton(btnContacts);
            mListener.onNavSelected(NAV_CONTACTS);
        });
        btnLogout.setOnClickListener(view -> mListener.onNavSelected(NAV_LOGOUT));

        return v;
    }

    private void setSelectedButton(LinearLayout selected) {
        btnChats.setSelected(false);
        btnContacts.setSelected(false);
        selected.setSelected(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAvatar();
    }

    private void loadAvatar() {
        if (ivAvatar == null || userId <= 0) {
            return;
        }
        AppDatabase db = AppDatabase.getInstance(requireContext());
        User u = db.userDao().findById(userId);
        if (u != null && u.avatarUri != null) {
            ivAvatar.setImageURI(Uri.parse(u.avatarUri));
        } else {
            ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
        }
    }
}
