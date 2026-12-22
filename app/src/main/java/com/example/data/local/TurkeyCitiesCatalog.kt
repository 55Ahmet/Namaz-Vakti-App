package com.example.data.local

import com.example.data.CityOption
import com.example.data.PrayerTimeUtils

/**
 * Built-in catalog of all 81 Turkish provinces with accurate coordinates for offline GPS matching
 * and Aladhan Diyanet (method 13) fallback. When online, official Diyanet SehirID / IlceID values
 * are fetched and synced from https://ezanvakti.emushaf.net/sehirler/2 and matched by Turkish name.
 */
object TurkeyCitiesCatalog {

    val allProvinces: List<CityOption> = listOf(
        CityOption("500", "Adana", "Adana", 37.0000, 35.3213),
        CityOption("501", "Adıyaman", "Adiyaman", 37.7648, 38.2786),
        CityOption("502", "Afyonkarahisar", "Afyonkarahisar", 38.7507, 30.5567),
        CityOption("503", "Ağrı", "Agri", 39.7191, 43.0503),
        CityOption("504", "Aksaray", "Aksaray", 38.3687, 34.0370),
        CityOption("505", "Amasya", "Amasya", 40.6499, 35.8353),
        CityOption("506", "Ankara", "Ankara", 39.9334, 32.8597),
        CityOption("507", "Antalya", "Antalya", 36.8969, 30.7133),
        CityOption("508", "Ardahan", "Ardahan", 41.1105, 42.7022),
        CityOption("509", "Artvin", "Artvin", 41.1828, 41.8183),
        CityOption("510", "Aydın", "Aydin", 37.8560, 27.8416),
        CityOption("511", "Balıkesir", "Balikesir", 39.6484, 27.8826),
        CityOption("512", "Bartın", "Bartin", 41.6344, 32.3375),
        CityOption("513", "Batman", "Batman", 37.8812, 41.1351),
        CityOption("514", "Bayburt", "Bayburt", 40.2552, 40.2249),
        CityOption("515", "Bilecik", "Bilecik", 40.1451, 29.9799),
        CityOption("516", "Bingöl", "Bingol", 38.8854, 40.4966),
        CityOption("517", "Bitlis", "Bitlis", 38.4006, 42.1095),
        CityOption("518", "Bolu", "Bolu", 40.7350, 31.6061),
        CityOption("519", "Burdur", "Burdur", 37.7203, 30.2908),
        CityOption("520", "Bursa", "Bursa", 40.1885, 29.0610),
        CityOption("521", "Çanakkale", "Canakkale", 40.1553, 26.4142),
        CityOption("522", "Çankırı", "Cankiri", 40.6013, 33.6134),
        CityOption("523", "Çorum", "Corum", 40.5506, 34.9556),
        CityOption("524", "Denizli", "Denizli", 37.7765, 29.0864),
        CityOption("525", "Diyarbakır", "Diyarbakir", 37.9144, 40.2306),
        CityOption("526", "Düzce", "Duzce", 40.8438, 31.1565),
        CityOption("527", "Edirne", "Edirne", 41.6818, 26.5623),
        CityOption("528", "Elazığ", "Elazig", 38.6810, 39.2264),
        CityOption("529", "Erzincan", "Erzincan", 39.7500, 39.5000),
        CityOption("530", "Erzurum", "Erzurum", 39.9043, 41.2679),
        CityOption("531", "Eskişehir", "Eskisehir", 39.7767, 30.5206),
        CityOption("532", "Gaziantep", "Gaziantep", 37.0662, 37.3833),
        CityOption("533", "Giresun", "Giresun", 40.9128, 38.3895),
        CityOption("534", "Gümüşhane", "Gumushane", 40.4603, 39.4814),
        CityOption("535", "Hakkari", "Hakkari", 37.5833, 43.7333),
        CityOption("536", "Hatay", "Hatay", 36.2021, 36.1604),
        CityOption("537", "Iğdır", "Igdir", 39.9167, 44.0333),
        CityOption("538", "Isparta", "Isparta", 37.7648, 30.5566),
        CityOption("539", "İstanbul", "Istanbul", 41.0082, 28.9784),
        CityOption("540", "İzmir", "Izmir", 38.4237, 27.1428),
        CityOption("541", "Kahramanmaraş", "Kahramanmaras", 37.5858, 36.9371),
        CityOption("542", "Karabük", "Karabuk", 41.2061, 32.6204),
        CityOption("543", "Karaman", "Karaman", 37.1759, 33.2287),
        CityOption("544", "Kars", "Kars", 40.6013, 43.0975),
        CityOption("545", "Kastamonu", "Kastamonu", 41.3887, 33.7827),
        CityOption("546", "Kayseri", "Kayseri", 38.7312, 35.4787),
        CityOption("547", "Kilis", "Kilis", 36.7184, 37.1212),
        CityOption("548", "Kırıkkale", "Kirikkale", 39.8468, 33.5153),
        CityOption("549", "Kırklareli", "Kirklareli", 41.7333, 27.2167),
        CityOption("550", "Kırşehir", "Kirsehir", 39.1425, 34.1709),
        CityOption("551", "Kocaeli", "Kocaeli", 40.8533, 29.8815),
        CityOption("552", "Konya", "Konya", 37.8667, 32.4833),
        CityOption("553", "Kütahya", "Kutahya", 39.4167, 29.9833),
        CityOption("554", "Malatya", "Malatya", 38.3552, 38.3095),
        CityOption("555", "Manisa", "Manisa", 38.6191, 27.4289),
        CityOption("556", "Mardin", "Mardin", 37.3212, 40.7245),
        CityOption("557", "Mersin", "Mersin", 36.8121, 34.6415),
        CityOption("558", "Muğla", "Mugla", 37.2153, 28.3636),
        CityOption("559", "Muş", "Mus", 38.9462, 41.7539),
        CityOption("560", "Nevşehir", "Nevsehir", 38.6244, 34.7239),
        CityOption("561", "Niğde", "Nigde", 37.9667, 34.6833),
        CityOption("562", "Ordu", "Ordu", 40.9839, 37.8764),
        CityOption("563", "Osmaniye", "Osmaniye", 37.0742, 36.2478),
        CityOption("564", "Rize", "Rize", 41.0201, 40.5234),
        CityOption("565", "Sakarya", "Sakarya", 40.7569, 30.3783),
        CityOption("566", "Samsun", "Samsun", 41.2867, 36.3300),
        CityOption("567", "Şanlıurfa", "Sanliurfa", 37.1591, 38.7969),
        CityOption("568", "Siirt", "Siirt", 37.9333, 41.9500),
        CityOption("569", "Sinop", "Sinop", 42.0231, 35.1531),
        CityOption("570", "Şırnak", "Sirnak", 37.5164, 42.4611),
        CityOption("571", "Sivas", "Sivas", 39.7477, 37.0179),
        CityOption("572", "Tekirdağ", "Tekirdag", 40.9833, 27.5167),
        CityOption("573", "Tokat", "Tokat", 40.3167, 36.5500),
        CityOption("574", "Trabzon", "Trabzon", 41.0015, 39.7178),
        CityOption("575", "Tunceli", "Tunceli", 39.1079, 39.5401),
        CityOption("576", "Uşak", "Usak", 38.6823, 29.4082),
        CityOption("577", "Van", "Van", 38.4891, 43.4089),
        CityOption("578", "Yalova", "Yalova", 40.6500, 29.2667),
        CityOption("579", "Yozgat", "Yozgat", 39.8181, 34.8147),
        CityOption("580", "Zonguldak", "Zonguldak", 41.4564, 31.7987)
    )

    fun findNearestProvince(lat: Double, lon: Double): CityOption {
        return allProvinces.minByOrNull { city ->
            PrayerTimeUtils.haversineKm(lat, lon, city.lat, city.lon)
        } ?: allProvinces.first { it.name == "İstanbul" }
    }

    fun findByNormalizedName(name: String): CityOption? {
        val target = PrayerTimeUtils.normalizeTurkish(name)
        return allProvinces.firstOrNull {
            PrayerTimeUtils.normalizeTurkish(it.name) == target ||
                PrayerTimeUtils.normalizeTurkish(it.nameEn) == target
        }
    }
}
