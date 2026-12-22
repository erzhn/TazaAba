package kg.tazaaba.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.firebase.auth.FirebaseAuth
import kg.tazaaba.app.R
import kg.tazaaba.app.data.CacheStorage
import kg.tazaaba.app.data.HealthProfile
import kg.tazaaba.app.data.UserPrefs

// Профиль: аккаунт (вход/выход), профиль здоровья для ИИ, очистка данных
class ProfileActivity : AppCompatActivity() {

    private lateinit var switchRunner: MaterialSwitch
    private lateinit var switchAsthma: MaterialSwitch
    private lateinit var switchKids: MaterialSwitch
    private lateinit var switchElderly: MaterialSwitch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Insets.enable(this)
        setContentView(R.layout.activity_profile)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        Insets.applyTop(toolbar)
        toolbar.setNavigationOnClickListener { finish() }
        Insets.applyBottomWithKeyboard(findViewById(R.id.scroll), includeNavBar = true)

        showAccount()

        // Профиль здоровья: загружаем сохранённые значения и сохраняем при каждом изменении
        switchRunner = findViewById(R.id.switchRunner)
        switchAsthma = findViewById(R.id.switchAsthma)
        switchKids = findViewById(R.id.switchKids)
        switchElderly = findViewById(R.id.switchElderly)

        val profile = UserPrefs.getProfile(this)
        switchRunner.isChecked = profile.isRunner
        switchAsthma.isChecked = profile.hasAsthma
        switchKids.isChecked = profile.hasKids
        switchElderly.isChecked = profile.isElderly

        listOf(switchRunner, switchAsthma, switchKids, switchElderly).forEach {
            it.setOnCheckedChangeListener { _, _ -> saveProfile() }
        }

        findViewById<MaterialButton>(R.id.buttonClearCache).setOnClickListener {
            CacheStorage.clear(this)
            Toast.makeText(this, "Сохранённые данные о воздухе удалены", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveProfile() {
        UserPrefs.saveProfile(
            this, HealthProfile(
                isRunner = switchRunner.isChecked,
                hasAsthma = switchAsthma.isChecked,
                hasKids = switchKids.isChecked,
                isElderly = switchElderly.isChecked
            )
        )
    }

    private fun showAccount() {
        val user = FirebaseAuth.getInstance().currentUser
        val textAccount = findViewById<TextView>(R.id.textAccount)
        val textNote = findViewById<TextView>(R.id.textAccountNote)
        val textAvatar = findViewById<TextView>(R.id.textAvatar)
        val buttonAuth = findViewById<MaterialButton>(R.id.buttonAuth)

        if (user != null) {
            textAccount.text = user.email
            textNote.text = "Вы вошли в аккаунт · ИИ-функции доступны"
            textAvatar.text = user.email?.firstOrNull()?.uppercase() ?: "?"
            buttonAuth.text = "Выйти из аккаунта"
            buttonAuth.setOnClickListener { confirmLogout() }
        } else {
            textAccount.text = "Гостевой режим"
            textNote.text = "Войдите, чтобы пользоваться ИИ-советом и ИИ-агентом"
            textAvatar.text = "Г"
            buttonAuth.text = "Войти или зарегистрироваться"
            buttonAuth.setOnClickListener { openLogin() }
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Выйти из аккаунта?")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Выйти") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                openLogin()
            }
            .show()
    }

    // Открываем экран входа и закрываем все остальные экраны
    private fun openLogin() {
        UserPrefs.setGuest(this, false)
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
