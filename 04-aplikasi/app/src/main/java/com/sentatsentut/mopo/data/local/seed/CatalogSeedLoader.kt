package com.sentatsentut.mopo.data.local.seed

import android.content.Context
import com.sentatsentut.mopo.data.local.entity.MenuItemEntity
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.data.local.entity.ReviewLinkEntity
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ReviewPlatform
import com.sentatsentut.mopo.domain.util.InputValidators
import com.sentatsentut.mopo.domain.util.LocationHelper
import org.json.JSONObject

data class CatalogSeedPayload(
    val seedVersion: Int,
    val dataSource: String,
    val replaceMode: String,
    val restaurants: List<RestaurantEntity>,
    val menuItems: List<MenuItemEntity>,
    val reviewLinks: List<ReviewLinkEntity>
)

object CatalogSeedLoader {
    const val ASSET_PATH = "seed/mopo_catalog_jogja.json"

    fun loadFromAssets(context: Context, nowMillis: Long = System.currentTimeMillis()): CatalogSeedPayload? {
        val rawJson = runCatching {
            context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return null
        return parseAndValidate(rawJson, nowMillis)
    }

    fun parseAndValidate(rawJson: String, nowMillis: Long = System.currentTimeMillis()): CatalogSeedPayload? {
        return runCatching {
            val root = JSONObject(rawJson)
            val seedVersion = root.optInt("seedVersion", 0)
            if (seedVersion <= 0) return null
            val dataSource = root.optString("dataSource", "JOGJA_CURATED_V1").ifBlank { "JOGJA_CURATED_V1" }
            val replaceMode = root.optString("replaceMode", "FULL_SWAP")
            val restaurantsJson = root.getJSONArray("restaurants")
            if (restaurantsJson.length() == 0) return null

            val restaurants = mutableListOf<RestaurantEntity>()
            val menuItems = mutableListOf<MenuItemEntity>()
            val reviewLinks = mutableListOf<ReviewLinkEntity>()
            val seenIds = mutableSetOf<String>()

            for (i in 0 until restaurantsJson.length()) {
                val rObj = restaurantsJson.getJSONObject(i)
                val id = rObj.getString("id").trim()
                val name = rObj.getString("name").trim()
                if (id.isEmpty() || name.isEmpty() || !seenIds.add(id)) continue

                val lat = rObj.getDouble("latitude")
                val lng = rObj.getDouble("longitude")
                if (!LocationHelper.isInsideDiyBounds(lat, lng)) continue

                val minPrice = rObj.getLong("minPriceIdr")
                val maxPrice = rObj.getLong("maxPriceIdr")
                val sigPrice = rObj.getLong("signatureMenuPriceIdr")
                if (minPrice <= 0L || maxPrice < minPrice || sigPrice <= 0L) continue

                val primaryCategory = FoodCategory.fromNameSafe(rObj.getString("primaryCategory"))
                val area = JogjaArea.fromNameSafe(rObj.getString("area"))
                val imageAsset = rObj.optString("imageAssetName", "").trim()

                restaurants += RestaurantEntity(
                    id = id,
                    name = name,
                    primaryCategory = primaryCategory,
                    area = area,
                    address = rObj.optString("address", area.displayName).trim(),
                    latitude = lat,
                    longitude = lng,
                    minPriceIdr = minPrice,
                    maxPriceIdr = maxPrice,
                    openingHours = rObj.optString("openingHours", "08:00 – 21:00 WIB").trim(),
                    hasRealPriceBadge = rObj.optBoolean("hasRealPriceBadge", true),
                    signatureMenuName = rObj.optString("signatureMenuName", name).trim(),
                    signatureMenuPriceIdr = sigPrice,
                    imageAssetName = imageAsset,
                    descriptionId = rObj.optString("descriptionId", "").ifBlank { null },
                    descriptionEn = rObj.optString("descriptionEn", "").ifBlank { null },
                    isDummy = false,
                    dataSource = dataSource,
                    isActive = true,
                    updatedAt = nowMillis
                )

                val menusArr = rObj.optJSONArray("menuItems")
                if (menusArr != null) {
                    for (mIdx in 0 until menusArr.length()) {
                        val mObj = menusArr.getJSONObject(mIdx)
                        val mId = mObj.getString("id").trim()
                        val mName = mObj.getString("name").trim()
                        val mPrice = mObj.getLong("priceIdr")
                        if (mId.isEmpty() || mName.isEmpty() || mPrice <= 0L || mPrice > 10_000_000L) continue
                        menuItems += MenuItemEntity(
                            id = mId,
                            restaurantId = id,
                            name = mName,
                            category = FoodCategory.fromNameSafe(mObj.optString("category", primaryCategory.name)),
                            priceIdr = mPrice,
                            descriptionId = mObj.optString("descriptionId", "").trim(),
                            descriptionEn = mObj.optString("descriptionEn", "").trim(),
                            imageAssetName = mObj.optString("imageAssetName", imageAsset).trim(),
                            isSignature = mObj.optBoolean("isSignature", false),
                            sortOrder = mObj.optInt("sortOrder", mIdx + 1),
                            isDummy = false,
                            dataSource = dataSource
                        )
                    }
                }

                val reviewsArr = rObj.optJSONArray("reviewLinks")
                if (reviewsArr != null) {
                    for (rvIdx in 0 until reviewsArr.length()) {
                        val rvObj = reviewsArr.getJSONObject(rvIdx)
                        val rvId = rvObj.getString("id").trim()
                        val rvUrl = rvObj.getString("url").trim()
                        if (rvId.isEmpty() || !InputValidators.isSafeHttpsUrl(rvUrl)) continue
                        reviewLinks += ReviewLinkEntity(
                            id = rvId,
                            restaurantId = id,
                            platform = ReviewPlatform.fromNameSafe(rvObj.optString("platform", "TIKTOK")),
                            creatorHandle = rvObj.optString("creatorHandle", "").trim(),
                            titleId = rvObj.optString("titleId", "").trim(),
                            titleEn = rvObj.optString("titleEn", "").trim(),
                            url = rvUrl,
                            isDummy = false,
                            dataSource = dataSource
                        )
                    }
                }
            }

            if (restaurants.isEmpty()) return null

            CatalogSeedPayload(
                seedVersion = seedVersion,
                dataSource = dataSource,
                replaceMode = replaceMode,
                restaurants = restaurants,
                menuItems = menuItems,
                reviewLinks = reviewLinks
            )
        }.getOrNull()
    }
}
