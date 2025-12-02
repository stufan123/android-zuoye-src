package com.example.qqclone.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qqclone.R;
import com.example.qqclone.adapters.ContactAdapter;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.User;
import com.example.qqclone.db.UserDao;

import java.util.ArrayList;
import java.util.List;

public class ContactListFragment extends Fragment {
    private static final String ARG_USERID = "userId";

    public interface OnContactSelectedListener {
        void onContactSelected(long contactId);
    }

    private long userId;
    private ContactAdapter adapter;
    private OnContactSelectedListener contactSelectedListener;

    public static ContactListFragment newInstance(long userId) {
        ContactListFragment f = new ContactListFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_USERID, userId);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnContactSelectedListener) {
            contactSelectedListener = (OnContactSelectedListener) context;
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        if (getArguments()!=null) userId = getArguments().getLong(ARG_USERID);
        View v = inflater.inflate(R.layout.fragment_contact_list, container, false);
        RecyclerView rv = v.findViewById(R.id.rv_contacts);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ContactAdapter(contactId -> {
            if (contactSelectedListener != null) {
                contactSelectedListener.onContactSelected(contactId);
            }
        });
        rv.setAdapter(adapter);
        loadContacts();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadContacts();
    }

    @Override
    public void onDetach() {
        super.onDetach();
        contactSelectedListener = null;
    }

    private void loadContacts() {
        AppDatabase db = AppDatabase.getInstance(requireContext());
        UserDao ud = db.userDao();
        List<User> list = ud.getAll();
        List<User> display = new ArrayList<>();
        for (User u : list) {
            if (u.id != userId) {
                display.add(u);
            }
        }
        adapter.update(display);
    }
}
