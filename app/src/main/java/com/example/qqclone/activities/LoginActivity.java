package com.example.qqclone.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.qqclone.R;
import com.example.qqclone.db.AppDatabase;
import com.example.qqclone.db.User;
import com.example.qqclone.db.UserDao;
import com.example.qqclone.utils.PreferenceUtil;

public class LoginActivity extends AppCompatActivity {
    private EditText etAccount, etPassword;
    private CheckBox cbRemember;
    private PreferenceUtil preferenceUtil;
    private AppDatabase db;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = AppDatabase.getInstance(this);
        userDao = db.userDao();
        preferenceUtil = new PreferenceUtil(this);

        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        Button btnLogin = findViewById(R.id.btn_login);
        Button btnRegister = findViewById(R.id.btn_register);

        // 记住密码逻辑：如果之前记住过，自动填充并勾选
        if (preferenceUtil.isRemember()) {
            etAccount.setText(preferenceUtil.getSavedAccount());
            etPassword.setText(preferenceUtil.getSavedPassword());
            cbRemember.setChecked(true);
        }

        btnRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });

        btnLogin.setOnClickListener(v -> {
            String acc = etAccount.getText().toString().trim();
            String pwd = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(acc) || TextUtils.isEmpty(pwd)) {
                Toast.makeText(this, "请输入账号和密码", Toast.LENGTH_SHORT).show();
                return;
            }
            User u = userDao.findByAccount(acc);
            if (u != null && u.password.equals(pwd)) {
                // 登录成功后，保存登录信息
                // 如果用户勾选了记住密码，或者之前已经记住过，则继续记住
                boolean shouldRemember = cbRemember.isChecked() || preferenceUtil.isRemember();
                preferenceUtil.saveLogin(acc, pwd, shouldRemember);
                Intent it = new Intent(this, MainActivity.class);
                it.putExtra("userId", u.id);
                startActivity(it);
                finish();
            } else {
                Toast.makeText(this, "账号或密码错误", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
