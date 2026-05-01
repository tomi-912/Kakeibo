package com.example.kakeibo

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.content.Context

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val retrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val apiService = retrofit.create(ApiService::class.java)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ReceiptInputScreen(apiService)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptInputScreen(apiService: ApiService) {
    var storeName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 画像選択用のランチャー
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> imageUri = uri }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("レシート登録", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        // 店名入力
        OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            label = { Text("店名") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 金額入力
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("金額") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 画像選択ボタン
        Button(onClick = { launcher.launch("image/*") }) {
            Text("画像を選択")
        }

        // 画像プレビュー
        imageUri?.let { uri: Uri ->  // ← ここに : Uri を追加
            Spacer(modifier = Modifier.height(8.dp))
            AsyncImage(
                model = uri, // it ではなく uri を使う
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 送信ボタン
        Button(
            onClick = {
                scope.launch {
                    try {
                        // 画像があれば Base64 に変換してみる
                        val base64Image = imageUri?.let { uri ->
                            processAndEncodeImage(context, uri)
                        }

                        // ログに出力して確認（非常に長い文字列が出るはずです）
                        if (base64Image != null) {
                            println("Base64変換成功！ 文字数: ${base64Image.length}")
                        }

                        val request = TransactionRequest(
                            user_id = 1,
                            type_id = 2,
                            category_id = 1,
                            source_id = 1,
                            transaction_date = "2026-03-08", // 本来は今日の日付を取得
                            store_name = storeName,
                            amount = amount.toIntOrNull() ?: 0
                        )
                        val response = apiService.createTransaction(request)
                        if (response.isSuccessful) {
                            println("成功: ${response.body()?.id}")
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = storeName.isNotEmpty() && amount.isNotEmpty()
        ) {
            Text("サーバーへ送信")
        }
    }
}

/**
 * 画像を1024pxにリサイズし、Quality 80でBase64文字列に変換する
 */
fun processAndEncodeImage(context: Context, uri: Uri): String? {
    return try {
        // 1. UriからBitmapを読み込む
        val inputStream = context.contentResolver.openInputStream(uri)
        val originalBitmap = BitmapFactory.decodeStream(inputStream)

        // 2. リサイズ計算 (長い方の辺を1024pxにする)
        val width = originalBitmap.width
        val height = originalBitmap.height
        val scale = 1024f / maxOf(width, height).coerceAtLeast(1)

        val targetWidth = (width * scale).toInt()
        val targetHeight = (height * scale).toInt()

        // 3. リサイズ実行
        val resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, targetWidth, targetHeight, true)

        // 4. JPEG 圧縮 (Quality 80)
        val outputStream = ByteArrayOutputStream()
        resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val byteArray = outputStream.toByteArray()

        // 5. Base64 変換
        Base64.encodeToString(byteArray, Base64.NO_WRAP)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}