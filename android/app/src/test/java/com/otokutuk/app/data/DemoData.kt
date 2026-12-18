package com.otokutuk.app.data

/** Sample data shown on first launch (same as the web prototype). */
object DemoData {
    fun state() = AppState(
        activeVehicleId = "v1",
        vehicles = listOf(
            Vehicle("v1", "34 ABC 742", "Volkswagen", "Golf 1.5 eTSI Life", 2022, "Benzin (Hibrit)", 68420, 70000, "2027-01-14", "2027-04-22", "WVWZZZCDZNW104829"),
            Vehicle("v2", "06 KLM 189", "Renault", "Megane 1.3 TCe Icon", 2021, "Benzin", 94150, 100000, "2027-03-08", "2027-02-10", "VF1RFB00X66492011"),
        ),
        records = listOf(
            Record("r1", "v1", "fuel", "Opet UltraForce 95", "2026-12-14", 68420, 2156.0, "Opet Çekmeköy", "Tam depo alındı.",
                Extra(liters = 44.0, unitPrice = 49.0, fullTank = true, location = GeoLocation("Çekmeköy, İstanbul", 41.0332, 29.1741))),
            Record("r2", "v1", "part", "Ön Fren Balatası Seti", "2026-12-06", 67980, 4650.0, "Bostancı Bosch Car Service", "Aşınma sensörü ile birlikte değiştirildi.",
                Extra(partName = "Ön Fren Balatası (Takım)", partBrand = "Bosch OEM", qty = 1, labor = 1200.0, warrantyMonths = 12)),
            Record("r3", "v1", "fuel", "Shell V-Power Kurşunsuz", "2026-11-28", 67710, 2035.0, "Shell Ümraniye", "Şehir içi + TEM karma tüketim.",
                Extra(liters = 42.4, unitPrice = 48.0, fullTank = true)),
            Record("r4", "v1", "fault", "Lastik Basınç Sensörü Arızası", "2026-11-18", 67320, 1850.0, "Özkan Oto Elektrik", "Sol arka TPMS sensörü pil bittiği için yenilendi, arıza kodu silindi.",
                Extra(symptom = "Sarı lastik ikazı sönmüyor", action = "Sensör değişimi ve OBD kalibrasyon", status = "Tamamlandı")),
            Record("r5", "v1", "maintenance", "60.000 km Periyodik Bakım", "2026-10-05", 60120, 11400.0, "Doğuş Oto Yetkili Servis", "Motor yağı (0W-20), yağ/hava/polen/yakıt filtreleri ve genel kontrol.",
                Extra(serviceType = "Periyodik Bakım", nextKm = 70000)),
            Record("r6", "v1", "accident", "Arka Tampon Sürtme Hasarı", "2026-08-21", 58300, 7200.0, "Aksan Kaporta & Boya", "Otopark çıkışında hafif temas. Mini onarım/lokal boya yapıldı.",
                Extra(faultRatio = "Karşı Taraf %100", insurance = "Kasko (Hasarsızlık Korundu)", zones = listOf("rear-bumper", "right-rear-fender"),
                    zoneStatuses = mapOf("rear-bumper" to "local-paint", "right-rear-fender" to "painted"), reportNo = "TR-2026-44182")),
            Record("r7", "v1", "part", "Start-Stop Akü Değişimi", "2026-07-11", 56840, 6400.0, "Mutlu Akü Yetkili Bayi", "EFB 70Ah akü takıldı, araç beynine tanıtıldı.",
                Extra(partName = "EFB 70Ah Start-Stop Akü", partBrand = "Varta / OEM", qty = 1, labor = 400.0, warrantyMonths = 24)),
            Record("r8", "v1", "repair", "Klima Gazı & Dezenfeksiyon", "2026-06-15", 55100, 2300.0, "Anadolu Oto Klima", "R1234yf gaz dolumu ve kaçak testi yapıldı.",
                Extra(symptom = "Soğutma performansı düştü", action = "Vakumlama + gaz dolumu", status = "Tamamlandı")),
            Record("r9", "v2", "fuel", "Petrol Ofisi V/Max 95", "2026-12-10", 94150, 2205.0, "PO Çankaya", "Ankara şehir içi.",
                Extra(liters = 45.0, unitPrice = 49.0, fullTank = true)),
            Record("r10", "v2", "maintenance", "Triger Seti & Devirdaim", "2026-10-18", 91200, 16800.0, "Şaşmaz Oto Teknik", "Ağır bakım kapsamında V kayışı dahil yenilendi.",
                Extra(serviceType = "Ağır Bakım", nextKm = 100000)),
        ),
    )
}
