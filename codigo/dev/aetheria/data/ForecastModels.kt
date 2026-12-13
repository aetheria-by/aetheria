package dev.aetheria.data

import dev.aetheria.L
import dev.aetheria.R

/**
 * One numerical weather model from Open-Meteo's catalogue. The [id] is what
 * goes into the API's `models=` parameter; everything else is display data
 * for the model picker and the data-sources screen. Ids were checked against
 * https://open-meteo.com/en/docs; retired models are left out.
 */
data class ForecastModel(
    /** The id Open-Meteo expects in `models=`. */
    val id: String,
    /** Display name in the model picker. */
    val name: String,
    /** Who runs the model. */
    val provider: String,
    /** Where it performs best — its native high-resolution domain. */
    val region: String,
    /** One-line technical note (resolution, range). */
    val detail: String,
    /** How the underlying open data may be used. */
    val licence: String,
    /** Provider website, shown on the data-sources screen. */
    val url: String,
)

/**
 * One row of the model catalogue. Region/detail/licence texts are localised,
 * so they live as string resources and are resolved when the model is built.
 */
private data class ModelRow(
    val id: String,
    val name: String,
    val provider: String,
    val url: String,
    val regionRes: Int,
    val detailRes: Int,
    val licence: String? = null,
    val licenceRes: Int? = null,
) {
    fun build(): ForecastModel = ForecastModel(
        id = id,
        name = name,
        provider = provider,
        region = L.s(regionRes),
        detail = L.s(detailRes),
        licence = licence ?: licenceRes?.let { L.s(it) } ?: "",
        url = url,
    )
}

object ForecastModels {
    // "best_match" lets Open-Meteo pick the model itself; see [auto].
    const val AUTO = "best_match"

    // Getters so the texts follow a language change.
    val all: List<ForecastModel> get() = listOf(auto) + MODEL_ROWS.map { it.build() }

    val auto: ForecastModel get() = ForecastModel(
        id = AUTO,
        name = L.s(R.string.d_model_auto_name),
        provider = "Open-Meteo",
        region = L.s(R.string.d_model_auto_region),
        detail = L.s(R.string.d_model_auto_detail),
        licence = "CC BY 4.0",
        url = "https://open-meteo.com",
    )

    private val MODEL_ROWS = listOf(
        ModelRow(
            "ecmwf_ifs", "ECMWF IFS", "European Centre for Medium-Range Weather Forecasts",
            "https://www.ecmwf.int",
            R.string.d_model_ecmwf_ifs_region, R.string.d_model_ecmwf_ifs_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "ecmwf_aifs025_single", "ECMWF AIFS", "European Centre for Medium-Range Weather Forecasts",
            "https://www.ecmwf.int",
            R.string.d_model_ecmwf_aifs025_single_region, R.string.d_model_ecmwf_aifs025_single_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "dwd_icon_seamless", "DWD ICON", "Deutscher Wetterdienst",
            "https://www.dwd.de",
            R.string.d_model_dwd_icon_region, R.string.d_model_dwd_icon_detail,
            "CC BY 4.0 (DWD Open Data)",
        ),
        ModelRow(
            "ncep_gfs_seamless", "GFS & HRRR", "NOAA / NCEP",
            "https://www.weather.gov",
            R.string.d_model_ncep_gfs_region, R.string.d_model_ncep_gfs_detail,
            licenceRes = R.string.d_model_ncep_gfs_licence,
        ),
        ModelRow(
            "meteofrance_seamless", "Météo-France AROME & ARPEGE", "Météo-France",
            "https://meteofrance.com",
            R.string.d_model_meteofrance_region, R.string.d_model_meteofrance_detail,
            "Etalab Open Licence 2.0",
        ),
        ModelRow(
            "ukmo_seamless", "UK Met Office", "Met Office",
            "https://www.metoffice.gov.uk",
            R.string.d_model_ukmo_region, R.string.d_model_ukmo_detail,
            "CC BY-SA 4.0",
        ),
        ModelRow(
            "knmi_seamless", "KNMI Harmonie", "Royal Netherlands Meteorological Institute",
            "https://www.knmi.nl",
            R.string.d_model_knmi_region, R.string.d_model_knmi_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "dmi_seamless", "DMI Harmonie", "Danish Meteorological Institute",
            "https://www.dmi.dk",
            R.string.d_model_dmi_region, R.string.d_model_dmi_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "metno_seamless", "MET Norway Nordic", "Norwegian Meteorological Institute",
            "https://www.met.no",
            R.string.d_model_metno_region, R.string.d_model_metno_detail,
            "CC BY 4.0 / NLOD",
        ),
        ModelRow(
            "meteoswiss_icon_seamless", "MeteoSwiss ICON", "MeteoSwiss",
            "https://www.meteoswiss.admin.ch",
            R.string.d_model_meteoswiss_icon_region, R.string.d_model_meteoswiss_icon_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "geosphere_seamless", "GeoSphere Austria", "GeoSphere Austria",
            "https://www.geosphere.at",
            R.string.d_model_geosphere_region, R.string.d_model_geosphere_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "italia_meteo_arpae_icon_2i", "ItaliaMeteo ICON-2I", "ItaliaMeteo / ARPAE",
            "https://www.italiameteo.eu",
            R.string.d_model_italia_meteo_arpae_icon_2i_region, R.string.d_model_italia_meteo_arpae_icon_2i_detail,
            "CC BY 4.0",
        ),
        ModelRow(
            "cmc_gem_seamless", "GEM", "Environment and Climate Change Canada",
            "https://weather.gc.ca",
            R.string.d_model_cmc_gem_region, R.string.d_model_cmc_gem_detail,
            "ECCC Open Data Licence",
        ),
        ModelRow(
            "jma_seamless", "JMA", "Japan Meteorological Agency",
            "https://www.jma.go.jp",
            R.string.d_model_jma_region, R.string.d_model_jma_detail,
            licenceRes = R.string.d_model_jma_licence,
        ),
        ModelRow(
            "cma_grapes_global", "CMA GRAPES", "China Meteorological Administration",
            "https://www.cma.gov.cn",
            R.string.d_model_cma_grapes_global_region, R.string.d_model_cma_grapes_global_detail,
            licenceRes = R.string.d_model_cma_grapes_global_licence,
        ),
        // Ordered roughly by global skill; the picker keeps this order.
    )

    fun byId(id: String?): ForecastModel {
        if (id != null) {
            all.firstOrNull { it.id == id }?.let { return it }
            legacyReplacement(id)?.let { replacement -> return all.first { it.id == replacement } }
        }
        return auto
    }

    /** Older Open-Meteo aliases that may still be stored in settings. */
    private fun legacyReplacement(id: String): String? = when (id) {
        "icon_seamless" -> "dwd_icon_seamless"
        "gfs_seamless" -> "ncep_gfs_seamless"
        "gem_seamless" -> "cmc_gem_seamless"
        "ecmwf_ifs025" -> "ecmwf_ifs"
        else -> null
    }

    /** Maps a stored id to one the API accepts, falling back to automatic. */
    fun resolve(id: String?): String = byId(id).id
}
