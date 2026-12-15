package com.photoaipro.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.drawable.GradientDrawable

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private lateinit var photo: ImageView
    private lateinit var prompt: EditText
    private lateinit var status: TextView

    private var original: Bitmap? = null
    private var result: Bitmap? = null

    private val white = Color.WHITE
    private val muted = Color.rgb(165, 165, 185)
    private val accent = Color.rgb(143, 102, 255)
    private val dark = Color.rgb(18, 18, 29)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
    }

    private fun buildInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(30))
        }

        val header = TextView(this).apply {
            text = "PHOTO AI PRO"
            textSize = 27f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        content.addView(header)

        val subtitle = TextView(this).apply {
            text = "ТВОЯ AI-ФОТОСТУДИЯ"
            textSize = 12f
            letterSpacing = 2f
            gravity = Gravity.CENTER
            setTextColor(accent)
            setPadding(0, dp(7), 0, dp(22))
        }
        content.addView(subtitle)

        val section = label("МОЯ ФОТОГРАФИЯ")
        content.addView(section)

        photo = ImageView(this).apply {
            setBackgroundColor(Color.rgb(34, 34, 49))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(android.R.drawable.ic_menu_gallery)
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        content.addView(photo, LinearLayout.LayoutParams(
            -1, dp(300)
        ).apply {
            bottomMargin = dp(12)
        })

        val choose = button("＋  ВЫБРАТЬ ФОТОГРАФИЮ")
        choose.setOnClickListener { openGallery() }
        content.addView(choose)

        content.addView(label("ИНСТРУМЕНТЫ ОБРАБОТКИ"))

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        addSmallButton(row1, "✨ Улучшить") {
            applyFilter("enhance")
        }
        addSmallButton(row1, "☀️ Свет") {
            applyFilter("light")
        }
        addSmallButton(row1, "🎨 Цвет") {
            applyFilter("color")
        }
        content.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        addSmallButton(row2, "⬛ Ч/Б") {
            applyFilter("bw")
        }
        addSmallButton(row2, "🌅 Тёплый") {
            applyFilter("warm")
        }
        addSmallButton(row2, "↩ Сброс") {
            resetPhoto()
        }
        content.addView(row2)

        content.addView(label("ОПИСАНИЕ ДЛЯ ИСКУССТВЕННОГО ИНТЕЛЛЕКТА"))

        prompt = EditText(this).apply {
            hint = "Например: замени фон на студийный..."
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 15f
            gravity = Gravity.TOP
            minLines = 3
            maxLines = 5
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(Color.rgb(34, 34, 49), 14)
        }
        content.addView(prompt, LinearLayout.LayoutParams(
            -1, dp(115)
        ))

        val ai = button("✦  СОЗДАТЬ AI-ФОТО")
        ai.setOnClickListener {
            showAiInfo()
        }
        content.addView(ai)

        val save = button("↓  СОХРАНИТЬ РЕЗУЛЬТАТ")
        save.setOnClickListener {
            savePhoto()
        }
        content.addView(save)

        status = TextView(this).apply {
            text = "Готово к работе. Выберите фотографию."
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(18), 0, dp(5))
        }
        content.addView(status)

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun label(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(22), 0, dp(12))
        }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun button(text: String): Button {
        return Button(this).apply {
            this.text = text
            textSize = 13f
            isAllCaps = false
            setTextColor(white)
            background = rounded(accent, 14)
            setPadding(dp(8), dp(10), dp(8), dp(10))
            val params = LinearLayout.LayoutParams(-1, dp(54))
            params.topMargin = dp(10)
            layoutParams = params
        }
    }

    private fun addSmallButton(
        row: LinearLayout,
        text: String,
        action: () -> Unit
    ) {
        val b = Button(this).apply {
            this.text = text
            textSize = 10f
            isAllCaps = false
            setTextColor(white)
            background = rounded(Color.rgb(48, 43, 70), 12)
            setOnClickListener { action() }
        }

        row.addView(b, LinearLayout.LayoutParams(
            0, dp(53), 1f
        ).apply {
            setMargins(dp(3), dp(3), dp(3), dp(3))
        })
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        startActivityForResult(intent, 100)
    }

    @Deprecated("Using compatible activity result API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 &&
            resultCode == Activity.RESULT_OK) {

            val uri = data?.data ?: return

            try {
                contentResolver.openInputStream(uri).use { stream ->
                    original = BitmapFactory.decodeStream(stream)
                }

                result = original
                showPhoto()
                status.text = "Фотография успешно загружена."
            } catch (e: Exception) {
                status.text = "Не удалось открыть фотографию."
            }
        }

        if (requestCode == 200 &&
            resultCode == Activity.RESULT_OK) {

            val uri = data?.data ?: return

            try {
                contentResolver.openOutputStream(uri).use { stream ->
                    if (stream == null) throw Exception("No stream")
                    result?.compress(
                        Bitmap.CompressFormat.JPEG,
                        95,
                        stream
                    )
                }
                status.text = "Фотография сохранена!"
                Toast.makeText(
                    this, "Сохранение завершено",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                status.text = "Ошибка сохранения фотографии."
            }
        }
    }

    private fun showPhoto() {
        photo.setPadding(0, 0, 0, 0)
        photo.setImageBitmap(result)
    }

    private fun resetPhoto() {
        val bitmap = original ?: return noPhoto()
        result = bitmap
        showPhoto()
        status.text = "Оригинальная фотография восстановлена."
    }

    private fun applyFilter(type: String) {
        val source = original ?: return noPhoto()

        try {
            val matrix = when (type) {
                "bw" -> ColorMatrix().apply {
                    setSaturation(0f)
                }
                "warm" -> ColorMatrix(floatArrayOf(
                    1.15f, 0f, 0f, 0f, 12f,
                    0f, 1.02f, 0f, 0f, 3f,
                    0f, 0f, 0.84f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                ))
                "light" -> ColorMatrix(floatArrayOf(
                    1f, 0f, 0f, 0f, 28f,
                    0f, 1f, 0f, 0f, 28f,
                    0f, 0f, 1f, 0f, 28f,
                    0f, 0f, 0f, 1f, 0f
                ))
                "color" -> ColorMatrix().apply {
                    setSaturation(1.4f)
                }
                else -> ColorMatrix(floatArrayOf(
                    1.08f, 0f, 0f, 0f, 8f,
                    0f, 1.08f, 0f, 0f, 8f,
                    0f, 0f, 1.08f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }

            val output = Bitmap.createBitmap(
                source.width,
                source.height,
                Bitmap.Config.ARGB_8888
            )

            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(matrix)
            }

            canvas.drawBitmap(source, 0f, 0f, paint)

            result = output
            showPhoto()
            status.text = "Обработка применена. Можно сохранить."
        } catch (e: Exception) {
            status.text = "Ошибка обработки изображения."
        }
    }

    private fun savePhoto() {
        val bitmap = result ?: return noPhoto()

        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/jpeg"
            putExtra(
                Intent.EXTRA_TITLE,
                "PHOTO_AI_PRO_${System.currentTimeMillis()}.jpg"
            )
        }

        startActivityForResult(intent, 200)
    }

    private fun showAiInfo() {
        if (original == null) {
            noPhoto()
            return
        }

        val description = prompt.text.toString().trim()

        if (description.isEmpty()) {
            prompt.error = "Напишите, что нужно изменить"
            return
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("AI-фотостудия")
            .setMessage(
                "Ваш запрос:\n\n$description\n\n" +
                "Для генерации и изменения изображения " +
                "необходимо подключить AI-сервер и API. " +
                "Сейчас эта функция ещё не подключена."
            )
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun noPhoto() {
        Toast.makeText(
            this,
            "Сначала выберите фотографию",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
