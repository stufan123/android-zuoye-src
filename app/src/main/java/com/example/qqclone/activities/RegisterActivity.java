package com.example.qqclone.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.qqclone.R;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.User;
import com.example.qqclone.db.UserDao;

public class RegisterActivity extends AppCompatActivity {
    private EditText etAccount, etPassword;
    private AppDatabase db;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = AppDatabase.getInstance(this);
        userDao = db.userDao();

        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        Button btnRegister = findViewById(R.id.btn_register);

        btnRegister.setOnClickListener(v -> {
            String acc = etAccount.getText().toString().trim();
            String pwd = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(acc) || TextUtils.isEmpty(pwd)) {
                Toast.makeText(this, "请输入账号和密码", Toast.LENGTH_SHORT).show();
                return;
            }
            if (userDao.findByAccount(acc) != null) {
                Toast.makeText(this, "该账号已存在", Toast.LENGTH_SHORT).show();
                finish(); // 返回登录界面
                return;
            }
            User u = new User(acc, pwd);
            long id = userDao.insert(u);
            Toast.makeText(this, "注册成功，id=" + id, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
