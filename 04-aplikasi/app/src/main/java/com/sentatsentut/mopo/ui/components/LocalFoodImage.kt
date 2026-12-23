package com.sentatsentut.mopo.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sentatsentut.mopo.R
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Maps all 42 bundled food image filenames to native drawable resources in res/drawable-nodpi/
 * so photos render reliably in both Android Studio Compose @Preview (Layoutlib) and runtime.
 */
@DrawableRes
fun foodDrawableRes(assetName: String): Int? {
    return when (assetName.trim().lowercase()) {
        "angkringan.jpg" -> R.drawable.food_angkringan
        "ayam_bakar_madu.jpg" -> R.drawable.food_ayam_bakar_madu
        "ayam_bakar_taliwang.jpg" -> R.drawable.food_ayam_bakar_taliwang
        "ayam_geprek.png" -> R.drawable.food_ayam_geprek
        "ayam_kremes.jpg" -> R.drawable.food_ayam_kremes
        "ayam_lalapan.jpg" -> R.drawable.food_ayam_lalapan
        "bacem_tahu.jpg" -> R.drawable.food_bacem_tahu
        "bakso_urat.jpg" -> R.drawable.food_bakso_urat
        "beras_kencur.jpg" -> R.drawable.food_beras_kencur
        "es_jeruk.jpg" -> R.drawable.food_es_jeruk
        "es_teh.jpg" -> R.drawable.food_es_teh
        "gado_gado.jpg" -> R.drawable.food_gado_gado
        "ikan_bakar.jpg" -> R.drawable.food_ikan_bakar
        "kerupuk.jpg" -> R.drawable.food_kerupuk
        "krecek.jpg" -> R.drawable.food_krecek
        "magelangan.jpg" -> R.drawable.food_magelangan
        "mendoan.jpg" -> R.drawable.food_mendoan
        "mie_ayam_bakso.jpg" -> R.drawable.food_mie_ayam_bakso
        "mie_rebus.png" -> R.drawable.food_mie_rebus
        "mie_rebus_jawa.jpg" -> R.drawable.food_mie_rebus_jawa
        "nasi_bakar.jpg" -> R.drawable.food_nasi_bakar
        "nasi_goreng.jpg" -> R.drawable.food_nasi_goreng
        "nasi_gudeg.jpg" -> R.drawable.food_nasi_gudeg
        "nasi_pecel.jpg" -> R.drawable.food_nasi_pecel
        "pecel_lele.jpg" -> R.drawable.food_pecel_lele
        "penyetan.jpg" -> R.drawable.food_penyetan
        "perkedel.jpg" -> R.drawable.food_perkedel
        "rawon.jpg" -> R.drawable.food_rawon
        "sate_ayam.jpg" -> R.drawable.food_sate_ayam
        "sate_bakar.jpg" -> R.drawable.food_sate_bakar
        "sayur_lodeh.jpg" -> R.drawable.food_sayur_lodeh
        "sop_ayam.jpg" -> R.drawable.food_sop_ayam
        "soto_ayam.jpg" -> R.drawable.food_soto_ayam
        "soto_bening.jpg" -> R.drawable.food_soto_bening
        "soto_daging.jpg" -> R.drawable.food_soto_daging
        "tahu_goreng.jpg" -> R.drawable.food_tahu_goreng
        "tape_singkong.jpg" -> R.drawable.food_tape_singkong
        "teh_tarik.jpg" -> R.drawable.food_teh_tarik
        "telur_dadar.jpg" -> R.drawable.food_telur_dadar
        "urap_sayur.jpg" -> R.drawable.food_urap_sayur
        "wedang_jahe.jpg" -> R.drawable.food_wedang_jahe
        "wedang_uwuh.jpg" -> R.drawable.food_wedang_uwuh
        else -> null
    }
}

/**
 * 100% local in-memory bitmap cache for additional/future image files in APK assets/images/.
 * Zero network requests, zero Coil/Glide/OkHttp dependencies.
 */
object LocalFoodImageCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(assetName: String): ImageBitmap? = runCatching { cache.get(assetName) }.getOrNull()

    fun decodeAndPut(context: Context, assetName: String, reqSizePx: Int = 512): ImageBitmap? {
        if (assetName.isBlank()) return null
        get(assetName)?.let { return it }

        val decoded = runCatching {
            val assets = context.assets ?: return null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            assets.open("images/$assetName").use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            if (maxDim > 0) {
                while (maxDim / sampleSize > reqSizePx * 2) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            assets.open("images/$assetName").use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
            }
        }.getOrNull()

        if (decoded != null) {
            runCatching { cache.put(assetName, decoded) }
        }
        return decoded
    }
}

fun foodCategoryIcon(category: FoodCategory): ImageVector = when (category) {
    FoodCategory.SOUPY -> Icons.Rounded.SoupKitchen
    FoodCategory.FRIED -> Icons.Rounded.Fastfood
    FoodCategory.BOILED -> Icons.Rounded.RiceBowl
    FoodCategory.GRILLED -> Icons.Rounded.OutdoorGrill
    FoodCategory.OTHER -> Icons.Rounded.LunchDining
}

@Composable
fun LocalFoodImage(
    assetName: String,
    contentDescription: String,
    category: FoodCategory,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    fallbackIconSize: Dp = 28.dp
) {
    val extendedColors = LocalMopoColors.current
    val (bgColor, fgColor) = extendedColors.categoryColors(category)
    val drawableRes = remember(assetName) { foodDrawableRes(assetName) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val isPreview = LocalInspectionMode.current
            val context = LocalContext.current
            var bitmap by remember(assetName, isPreview) {
                mutableStateOf(
                    if (isPreview) {
                        runCatching {
                            LocalFoodImageCache.decodeAndPut(context, assetName, reqSizePx = 256)
                        }.getOrNull()
                    } else {
                        LocalFoodImageCache.get(assetName)
                    }
                )
            }

            if (!isPreview) {
                LaunchedEffect(assetName) {
                    if (bitmap == null && assetName.isNotBlank()) {
                        bitmap = withContext(Dispatchers.IO) {
                            LocalFoodImageCache.decodeAndPut(context, assetName)
                        }
                    }
                }
            }

            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = foodCategoryIcon(category),
                    contentDescription = contentDescription,
                    tint = fgColor,
                    modifier = Modifier.size(fallbackIconSize)
                )
            }
        }
    }
}
