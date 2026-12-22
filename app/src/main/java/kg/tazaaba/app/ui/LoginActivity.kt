package kg.tazaaba.app.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kg.tazaaba.app.R
import kg.tazaaba.app.data.UserPrefs
import kg.tazaaba.app.util.NetworkHelper

// Экран входа и регистрации (Firebase Authentication, email + пароль).
// Это стартовый экран: если пользователь уже входил раньше — сразу открываем главную.
class LoginActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()

    private lateinit var layoutEmail: TextInputLayout
    private lateinit var layoutPassword: TextInputLayout
    private lateinit var editEmail: TextInputEditText
    private lateinit var editPassword: TextInputEditText
    private lateinit var textError: TextView
    private lateinit var textFormTitle: TextView
    private lateinit var progress: ProgressBar
    private lateinit var buttonSubmit: MaterialButton
    private lateinit var buttonSwitchMode: MaterialButton

    // false — режим «Вход», true — режим «Регистрация»
    private var isRegisterMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Firebase сам хранит сессию. Если пользователь уже вошёл (или выбрал гостевой режим)
        // в прошлый раз — экран входа пропускаем
        if (auth.currentUser != null || UserPrefs.isGuest(this)) {
            openMain()
            return
        }

        Insets.enable(this)
        setContentView(R.layout.activity_login)
        Insets.applyAll(findViewById(R.id.loginRoot))

        layoutEmail = findViewById(R.id.layoutEmail)
        layoutPassword = findViewById(R.id.layoutPassword)
        editEmail = findViewById(R.id.editEmail)
        editPassword = findViewById(R.id.editPassword)
        textError = findViewById(R.id.textError)
        textFormTitle = findViewById(R.id.textFormTitle)
        progress = findViewById(R.id.progress)
        buttonSubmit = findViewById(R.id.buttonSubmit)
        buttonSwitchMode = findViewById(R.id.buttonSwitchMode)

        buttonSubmit.setOnClickListener { submit() }
        buttonSwitchMode.setOnClickListener { switchMode() }
        findViewById<MaterialButton>(R.id.buttonGuest).setOnClickListener {
            UserPrefs.setGuest(this, true)
            openMain()
        }
    }

    private fun switchMode() {
        isRegisterMode = !isRegisterMode
        textFormTitle.text = if (isRegisterMode) "Регистрация" else "Вход в аккаунт"
        buttonSubmit.text = if (isRegisterMode) "Создать аккаунт" else "Войти"
        buttonSwitchMode.text = if (isRegisterMode) "Уже есть аккаунт? Войти"
        else "Нет аккаунта? Зарегистрироваться"
        textError.visibility = View.GONE
    }

    private fun submit() {
        val email = editEmail.text.toString().trim()
        val password = editPassword.text.toString()

        // 1. Проверка полей ещё до обращения к серверу
        layoutEmail.error = null
        layoutPassword.error = null
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.error = "Введите корректный email"
            return
        }
        if (password.length < 6) {
            layoutPassword.error = "Пароль должен быть не короче 6 символов"
            return
        }
        // 2. Без интернета Firebase не сможет проверить пароль
        if (!NetworkHelper.isOnline(this)) {
            showError("Нет подключения к интернету")
            return
        }

        setLoading(true)
        // 3. Запрос к Firebase: регистрация или вход
        val task = if (isRegisterMode) auth.createUserWithEmailAndPassword(email, password)
        else auth.signInWithEmailAndPassword(email, password)

        task.addOnCompleteListener { result ->
            setLoading(false)
            if (result.isSuccessful) {
                UserPrefs.setGuest(this, false)
                openMain()
            } else {
                showError(errorText(result.exception))
            }
        }
    }

    // Перевод ошибок Firebase в понятные сообщения
    private fun errorText(e: Exception?): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "Слишком простой пароль"
        is FirebaseAuthUserCollisionException -> "Этот email уже зарегистрирован. Попробуйте войти"
        is FirebaseAuthInvalidUserException -> "Пользователь с таким email не найден"
        is FirebaseAuthInvalidCredentialsException -> "Неверный email или пароль"
        is FirebaseNetworkException -> "Нет подключения к интернету"
        else -> "Ошибка: ${e?.localizedMessage ?: "неизвестная"}"
    }

    private fun showError(text: String) {
        textError.text = text
        textError.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        buttonSubmit.isEnabled = !loading
        textError.visibility = View.GONE
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish() // чтобы кнопка «Назад» не возвращала на экран входа
    }
}
