package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone

const val PRIMARY_WORKSPACE_ID: String = "default"

fun normalizePhoneTo08(raw: String): String {
  val digits = raw.filter { it.isDigit() }
  if (digits.isBlank()) return ""
  return when {
    digits.startsWith("628") -> "0" + digits.substring(2)
    digits.startsWith("62") && digits.length > 2 -> "0" + digits.substring(2)
    digits.startsWith("8") -> "0$digits"
    else -> digits
  }
}

fun normalizePhoneTo62(raw: String): String {
  val digits = raw.filter { it.isDigit() }
  if (digits.isBlank()) return ""
  return when {
    digits.startsWith("62") -> digits
    digits.startsWith("0") -> "62" + digits.drop(1)
    digits.startsWith("8") -> "62$digits"
    else -> digits
  }
}

fun isSamePhone(a: String, b: String): Boolean {
  val normA = normalizePhoneTo62(a)
  val normB = normalizePhoneTo62(b)
  return normA.isNotBlank() && normA == normB
}

fun normalizeEmail(raw: String): String = raw.trim().lowercase()

fun hashPasswordSha256(raw: String): String {
  if (raw.isBlank()) return ""
  val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
  return bytes.joinToString("") { "%02x".format(it) }
}

@Keep
@IgnoreExtraProperties
data class AdminAccount(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val email: String = "",
  val phone: String = "",
  val passwordHash: String = "",
  val primaryWorkspaceId: String = PRIMARY_WORKSPACE_ID,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ActiveOperatorSession(
  val isAdmin: Boolean = true,
  val displayName: String = "Admin / Pemilik",
  val email: String = "",
  val phone: String = "",
  val roleLabel: String = "Admin",
  val workspaceId: String = PRIMARY_WORKSPACE_ID,
  val employeeId: String = "",
  val permissions: Set<String> = emptySet()
)

fun ActiveOperatorSession.hasPermission(key: String): Boolean =
  isAdmin || key in permissions

fun ActiveOperatorSession.hasAnyPermission(vararg keys: String): Boolean =
  isAdmin || keys.any { it in permissions }

data class PendingAuthCredentials(
  val isRegister: Boolean = false,
  val adminName: String = "",
  val businessName: String = "",
  val city: String = "",
  val address: String = "",
  val businessPhone: String = "",
  val defaultRentalUnit: String = "Hari",
  val email: String = "",
  val phone: String = "",
  val identifier: String = "",
  val password: String = ""
)

val INDONESIA_CITY_OPTIONS: List<String> = listOf(
  // DKI Jakarta
  "Kota Jakarta Pusat, DKI Jakarta",
  "Kota Jakarta Selatan, DKI Jakarta",
  "Kota Jakarta Timur, DKI Jakarta",
  "Kota Jakarta Barat, DKI Jakarta",
  "Kota Jakarta Utara, DKI Jakarta",
  "Kabupaten Kepulauan Seribu, DKI Jakarta",

  // Jawa Barat
  "Kota Bandung, Jawa Barat",
  "Kota Bekasi, Jawa Barat",
  "Kota Bogor, Jawa Barat",
  "Kota Cimahi, Jawa Barat",
  "Kota Cirebon, Jawa Barat",
  "Kota Depok, Jawa Barat",
  "Kota Sukabumi, Jawa Barat",
  "Kota Tasikmalaya, Jawa Barat",
  "Kota Banjar, Jawa Barat",
  "Kabupaten Bandung, Jawa Barat",
  "Kabupaten Bandung Barat, Jawa Barat",
  "Kabupaten Bekasi, Jawa Barat",
  "Kabupaten Bogor, Jawa Barat",
  "Kabupaten Ciamis, Jawa Barat",
  "Kabupaten Cianjur, Jawa Barat",
  "Kabupaten Cirebon, Jawa Barat",
  "Kabupaten Garut, Jawa Barat",
  "Kabupaten Indramayu, Jawa Barat",
  "Kabupaten Karawang, Jawa Barat",
  "Kabupaten Kuningan, Jawa Barat",
  "Kabupaten Majalengka, Jawa Barat",
  "Kabupaten Pangandaran, Jawa Barat",
  "Kabupaten Purwakarta, Jawa Barat",
  "Kabupaten Subang, Jawa Barat",
  "Kabupaten Sukabumi, Jawa Barat",
  "Kabupaten Sumedang, Jawa Barat",
  "Kabupaten Tasikmalaya, Jawa Barat",

  // Jawa Tengah
  "Kota Semarang, Jawa Tengah",
  "Kota Surakarta (Solo), Jawa Tengah",
  "Kota Salatiga, Jawa Tengah",
  "Kota Magelang, Jawa Tengah",
  "Kota Pekalongan, Jawa Tengah",
  "Kota Tegal, Jawa Tengah",
  "Kabupaten Banjarnegara, Jawa Tengah",
  "Kabupaten Banyumas, Jawa Tengah",
  "Kabupaten Batang, Jawa Tengah",
  "Kabupaten Blora, Jawa Tengah",
  "Kabupaten Boyolali, Jawa Tengah",
  "Kabupaten Brebes, Jawa Tengah",
  "Kabupaten Cilacap, Jawa Tengah",
  "Kabupaten Demak, Jawa Tengah",
  "Kabupaten Grobogan, Jawa Tengah",
  "Kabupaten Jepara, Jawa Tengah",
  "Kabupaten Karanganyar, Jawa Tengah",
  "Kabupaten Kebumen, Jawa Tengah",
  "Kabupaten Kendal, Jawa Tengah",
  "Kabupaten Klaten, Jawa Tengah",
  "Kabupaten Kudus, Jawa Tengah",
  "Kabupaten Magelang, Jawa Tengah",
  "Kabupaten Pati, Jawa Tengah",
  "Kabupaten Pekalongan, Jawa Tengah",
  "Kabupaten Pemalang, Jawa Tengah",
  "Kabupaten Purbalingga, Jawa Tengah",
  "Kabupaten Purworejo, Jawa Tengah",
  "Kabupaten Rembang, Jawa Tengah",
  "Kabupaten Semarang, Jawa Tengah",
  "Kabupaten Sragen, Jawa Tengah",
  "Kabupaten Sukoharjo, Jawa Tengah",
  "Kabupaten Tegal, Jawa Tengah",
  "Kabupaten Temanggung, Jawa Tengah",
  "Kabupaten Wonogiri, Jawa Tengah",
  "Kabupaten Wonosobo, Jawa Tengah",

  // DI Yogyakarta
  "Kota Yogyakarta, DI Yogyakarta",
  "Kabupaten Bantul, DI Yogyakarta",
  "Kabupaten Gunungkidul, DI Yogyakarta",
  "Kabupaten Kulon Progo, DI Yogyakarta",
  "Kabupaten Sleman, DI Yogyakarta",

  // Jawa Timur
  "Kota Surabaya, Jawa Timur",
  "Kota Malang, Jawa Timur",
  "Kota Madiun, Jawa Timur",
  "Kota Kediri, Jawa Timur",
  "Kota Blitar, Jawa Timur",
  "Kota Mojokerto, Jawa Timur",
  "Kota Pasuruan, Jawa Timur",
  "Kota Probolinggo, Jawa Timur",
  "Kota Batu, Jawa Timur",
  "Kabupaten Bangkalan, Jawa Timur",
  "Kabupaten Banyuwangi, Jawa Timur",
  "Kabupaten Blitar, Jawa Timur",
  "Kabupaten Bojonegoro, Jawa Timur",
  "Kabupaten Bondowoso, Jawa Timur",
  "Kabupaten Gresik, Jawa Timur",
  "Kabupaten Jember, Jawa Timur",
  "Kabupaten Jombang, Jawa Timur",
  "Kabupaten Kediri, Jawa Timur",
  "Kabupaten Lamongan, Jawa Timur",
  "Kabupaten Lumajang, Jawa Timur",
  "Kabupaten Madiun, Jawa Timur",
  "Kabupaten Magetan, Jawa Timur",
  "Kabupaten Malang, Jawa Timur",
  "Kabupaten Mojokerto, Jawa Timur",
  "Kabupaten Nganjuk, Jawa Timur",
  "Kabupaten Ngawi, Jawa Timur",
  "Kabupaten Pacitan, Jawa Timur",
  "Kabupaten Pamekasan, Jawa Timur",
  "Kabupaten Pasuruan, Jawa Timur",
  "Kabupaten Ponorogo, Jawa Timur",
  "Kabupaten Probolinggo, Jawa Timur",
  "Kabupaten Sampang, Jawa Timur",
  "Kabupaten Sidoarjo, Jawa Timur",
  "Kabupaten Situbondo, Jawa Timur",
  "Kabupaten Sumenep, Jawa Timur",
  "Kabupaten Trenggalek, Jawa Timur",
  "Kabupaten Tuban, Jawa Timur",
  "Kabupaten Tulungagung, Jawa Timur",

  // Banten
  "Kota Tangerang, Banten",
  "Kota Cilegon, Banten",
  "Kota Serang, Banten",
  "Kota Tangerang Selatan, Banten",
  "Kabupaten Lebak, Banten",
  "Kabupaten Pandeglang, Banten",
  "Kabupaten Serang, Banten",
  "Kabupaten Tangerang, Banten",

  // Bali
  "Kota Denpasar, Bali",
  "Kabupaten Badung, Bali",
  "Kabupaten Bangli, Bali",
  "Kabupaten Buleleng, Bali",
  "Kabupaten Gianyar, Bali",
  "Kabupaten Jembrana, Bali",
  "Kabupaten Karangasem, Bali",
  "Kabupaten Klungkung, Bali",
  "Kabupaten Tabanan, Bali",

  // Aceh
  "Kota Banda Aceh, Aceh",
  "Kota Sabang, Aceh",
  "Kota Lhokseumawe, Aceh",
  "Kota Langsa, Aceh",
  "Kota Subulussalam, Aceh",
  "Kabupaten Aceh Selatan, Aceh",
  "Kabupaten Aceh Tenggara, Aceh",
  "Kabupaten Aceh Timur, Aceh",
  "Kabupaten Aceh Tengah, Aceh",
  "Kabupaten Aceh Barat, Aceh",
  "Kabupaten Aceh Besar, Aceh",
  "Kabupaten Pidie, Aceh",
  "Kabupaten Aceh Utara, Aceh",
  "Kabupaten Simeulue, Aceh",
  "Kabupaten Aceh Singkil, Aceh",
  "Kabupaten Bireuen, Aceh",
  "Kabupaten Aceh Barat Daya, Aceh",
  "Kabupaten Gayo Lues, Aceh",
  "Kabupaten Aceh Jaya, Aceh",
  "Kabupaten Nagan Raya, Aceh",
  "Kabupaten Aceh Tamiang, Aceh",
  "Kabupaten Bener Meriah, Aceh",
  "Kabupaten Pidie Jaya, Aceh",

  // Sumatera Utara
  "Kota Medan, Sumatera Utara",
  "Kota Binjai, Sumatera Utara",
  "Kota Pematangsiantar, Sumatera Utara",
  "Kota Tanjungbalai, Sumatera Utara",
  "Kota Tebing Tinggi, Sumatera Utara",
  "Kota Sibolga, Sumatera Utara",
  "Kota Padangsidimpuan, Sumatera Utara",
  "Kota Gunungsitoli, Sumatera Utara",
  "Kabupaten Deli Serdang, Sumatera Utara",
  "Kabupaten Langkat, Sumatera Utara",
  "Kabupaten Karo, Sumatera Utara",
  "Kabupaten Simalungun, Sumatera Utara",
  "Kabupaten Asahan, Sumatera Utara",
  "Kabupaten Labuhanbatu, Sumatera Utara",
  "Kabupaten Tapanuli Utara, Sumatera Utara",
  "Kabupaten Tapanuli Selatan, Sumatera Utara",
  "Kabupaten Tapanuli Tengah, Sumatera Utara",
  "Kabupaten Dairi, Sumatera Utara",
  "Kabupaten Toba, Sumatera Utara",
  "Kabupaten Mandailing Natal, Sumatera Utara",
  "Kabupaten Nias, Sumatera Utara",
  "Kabupaten Nias Selatan, Sumatera Utara",
  "Kabupaten Nias Utara, Sumatera Utara",
  "Kabupaten Nias Barat, Sumatera Utara",
  "Kabupaten Pakpak Bharat, Sumatera Utara",
  "Kabupaten Humbang Hasundutan, Sumatera Utara",
  "Kabupaten Samosir, Sumatera Utara",
  "Kabupaten Serdang Bedagai, Sumatera Utara",
  "Kabupaten Batubara, Sumatera Utara",
  "Kabupaten Labuhanbatu Selatan, Sumatera Utara",
  "Kabupaten Labuhanbatu Utara, Sumatera Utara",

  // Sumatera Barat
  "Kota Padang, Sumatera Barat",
  "Kota Bukittinggi, Sumatera Barat",
  "Kota Payakumbuh, Sumatera Barat",
  "Kota Pariaman, Sumatera Barat",
  "Kota Padang Panjang, Sumatera Barat",
  "Kota Solok, Sumatera Barat",
  "Kota Sawahlunto, Sumatera Barat",
  "Kabupaten Agam, Sumatera Barat",
  "Kabupaten Lima Puluh Kota, Sumatera Barat",
  "Kabupaten Padang Pariaman, Sumatera Barat",
  "Kabupaten Pesisir Selatan, Sumatera Barat",
  "Kabupaten Solok Selatan, Sumatera Barat",
  "Kabupaten Tanah Datar, Sumatera Barat",
  "Kabupaten Sijunjung, Sumatera Barat",
  "Kabupaten Pasaman, Sumatera Barat",
  "Kabupaten Pasaman Barat, Sumatera Barat",
  "Kabupaten Kepulauan Mentawai, Sumatera Barat",

  // Riau
  "Kota Pekanbaru, Riau",
  "Kota Dumai, Riau",
  "Kabupaten Kampar, Riau",
  "Kabupaten Indragiri Hulu, Riau",
  "Kabupaten Indragiri Hilir, Riau",
  "Kabupaten Bengkalis, Riau",
  "Kabupaten Pelalawan, Riau",
  "Kabupaten Rokan Hulu, Riau",
  "Kabupaten Rokan Hilir, Riau",
  "Kabupaten Siak, Riau",
  "Kabupaten Kepulauan Meranti, Riau",

  // Kepulauan Riau
  "Kota Batam, Kepulauan Riau",
  "Kota Tanjungpinang, Kepulauan Riau",
  "Kabupaten Bintan, Kepulauan Riau",
  "Kabupaten Karimun, Kepulauan Riau",
  "Kabupaten Lingga, Kepulauan Riau",
  "Kabupaten Natuna, Kepulauan Riau",
  "Kabupaten Kepulauan Anambas, Kepulauan Riau",

  // Jambi
  "Kota Jambi, Jambi",
  "Kota Sungaipenuh, Jambi",
  "Kabupaten Batanghari, Jambi",
  "Kabupaten Bungo, Jambi",
  "Kabupaten Kerinci, Jambi",
  "Kabupaten Merangin, Jambi",
  "Kabupaten Muaro Jambi, Jambi",
  "Kabupaten Sarolangun, Jambi",
  "Kabupaten Tanjung Jabung Barat, Jambi",
  "Kabupaten Tanjung Jabung Timur, Jambi",
  "Kabupaten Tebo, Jambi",

  // Sumatera Selatan
  "Kota Palembang, Sumatera Selatan",
  "Kota Lubuklinggau, Sumatera Selatan",
  "Kota Pagar Alam, Sumatera Selatan",
  "Kota Prabumulih, Sumatera Selatan",
  "Kabupaten Banyuasin, Sumatera Selatan",
  "Kabupaten Empat Lawang, Sumatera Selatan",
  "Kabupaten Lahat, Sumatera Selatan",
  "Kabupaten Muara Enim, Sumatera Selatan",
  "Kabupaten Musi Banyuasin, Sumatera Selatan",
  "Kabupaten Musi Rawas, Sumatera Selatan",
  "Kabupaten Musi Rawas Utara, Sumatera Selatan",
  "Kabupaten Ogan Ilir, Sumatera Selatan",
  "Kabupaten Ogan Komering Ilir, Sumatera Selatan",
  "Kabupaten Ogan Komering Ulu, Sumatera Selatan",
  "Kabupaten Ogan Komering Ulu Selatan, Sumatera Selatan",
  "Kabupaten Ogan Komering Ulu Timur, Sumatera Selatan",
  "Kabupaten Penukal Abab Lematang Ilir, Sumatera Selatan",

  // Bengkulu
  "Kota Bengkulu, Bengkulu",
  "Kabupaten Bengkulu Selatan, Bengkulu",
  "Kabupaten Bengkulu Tengah, Bengkulu",
  "Kabupaten Bengkulu Utara, Bengkulu",
  "Kabupaten Kaur, Bengkulu",
  "Kabupaten Kepahiang, Bengkulu",
  "Kabupaten Lebong, Bengkulu",
  "Kabupaten Mukomuko, Bengkulu",
  "Kabupaten Rejang Lebong, Bengkulu",
  "Kabupaten Seluma, Bengkulu",

  // Lampung
  "Kota Bandar Lampung, Lampung",
  "Kota Metro, Lampung",
  "Kabupaten Lampung Barat, Lampung",
  "Kabupaten Lampung Selatan, Lampung",
  "Kabupaten Lampung Tengah, Lampung",
  "Kabupaten Lampung Timur, Lampung",
  "Kabupaten Lampung Utara, Lampung",
  "Kabupaten Mesuji, Lampung",
  "Kabupaten Pesawaran, Lampung",
  "Kabupaten Pesisir Barat, Lampung",
  "Kabupaten Pringsewu, Lampung",
  "Kabupaten Tanggamus, Lampung",
  "Kabupaten Tulang Bawang, Lampung",
  "Kabupaten Tulang Bawang Barat, Lampung",
  "Kabupaten Way Kanan, Lampung",

  // Kepulauan Bangka Belitung
  "Kota Pangkalpinang, Bangka Belitung",
  "Kabupaten Bangka, Bangka Belitung",
  "Kabupaten Bangka Barat, Bangka Belitung",
  "Kabupaten Bangka Selatan, Bangka Belitung",
  "Kabupaten Bangka Tengah, Bangka Belitung",
  "Kabupaten Belitung, Bangka Belitung",
  "Kabupaten Belitung Timur, Bangka Belitung",

  // Nusa Tenggara Barat (NTB)
  "Kota Mataram, NTB",
  "Kota Bima, NTB",
  "Kabupaten Bima, NTB",
  "Kabupaten Dompu, NTB",
  "Kabupaten Lombok Barat, NTB",
  "Kabupaten Lombok Tengah, NTB",
  "Kabupaten Lombok Timur, NTB",
  "Kabupaten Lombok Utara, NTB",
  "Kabupaten Sumbawa, NTB",
  "Kabupaten Sumbawa Barat, NTB",

  // Nusa Tenggara Timur (NTT)
  "Kota Kupang, NTT",
  "Kabupaten Alor, NTT",
  "Kabupaten Belu, NTT",
  "Kabupaten Ende, NTT",
  "Kabupaten Flores Timur, NTT",
  "Kabupaten Lembata, NTT",
  "Kabupaten Malaka, NTT",
  "Kabupaten Manggarai, NTT",
  "Kabupaten Manggarai Barat, NTT",
  "Kabupaten Manggarai Timur, NTT",
  "Kabupaten Nagekeo, NTT",
  "Kabupaten Ngada, NTT",
  "Kabupaten Rote Ndao, NTT",
  "Kabupaten Sabu Raijua, NTT",
  "Kabupaten Sikka, NTT",
  "Kabupaten Sumba Barat, NTT",
  "Kabupaten Sumba Barat Daya, NTT",
  "Kabupaten Sumba Tengah, NTT",
  "Kabupaten Sumba Timur, NTT",
  "Kabupaten Timor Tengah Selatan, NTT",
  "Kabupaten Timor Tengah Utara, NTT",

  // Kalimantan Barat
  "Kota Pontianak, Kalimantan Barat",
  "Kota Singkawang, Kalimantan Barat",
  "Kabupaten Bengkayang, Kalimantan Barat",
  "Kabupaten Kapuas Hulu, Kalimantan Barat",
  "Kabupaten Kayong Utara, Kalimantan Barat",
  "Kabupaten Ketapang, Kalimantan Barat",
  "Kabupaten Kubu Raya, Kalimantan Barat",
  "Kabupaten Landak, Kalimantan Barat",
  "Kabupaten Melawi, Kalimantan Barat",
  "Kabupaten Mempawah, Kalimantan Barat",
  "Kabupaten Sambas, Kalimantan Barat",
  "Kabupaten Sanggau, Kalimantan Barat",
  "Kabupaten Sekadau, Kalimantan Barat",
  "Kabupaten Sintang, Kalimantan Barat",

  // Kalimantan Tengah
  "Kota Palangka Raya, Kalimantan Tengah",
  "Kabupaten Barito Selatan, Kalimantan Tengah",
  "Kabupaten Barito Timur, Kalimantan Tengah",
  "Kabupaten Barito Utara, Kalimantan Tengah",
  "Kabupaten Gunung Mas, Kalimantan Tengah",
  "Kabupaten Kapuas, Kalimantan Tengah",
  "Kabupaten Katingan, Kalimantan Tengah",
  "Kabupaten Kotawaringin Barat, Kalimantan Tengah",
  "Kabupaten Kotawaringin Timur, Kalimantan Tengah",
  "Kabupaten Lamandau, Kalimantan Tengah",
  "Kabupaten Murung Raya, Kalimantan Tengah",
  "Kabupaten Pulang Pisau, Kalimantan Tengah",
  "Kabupaten Sukamara, Kalimantan Tengah",
  "Kabupaten Seruyan, Kalimantan Tengah",

  // Kalimantan Selatan
  "Kota Banjarmasin, Kalimantan Selatan",
  "Kota Banjarbaru, Kalimantan Selatan",
  "Kabupaten Balangan, Kalimantan Selatan",
  "Kabupaten Banjar, Kalimantan Selatan",
  "Kabupaten Barito Kuala, Kalimantan Selatan",
  "Kabupaten Hulu Sungai Selatan, Kalimantan Selatan",
  "Kabupaten Hulu Sungai Tengah, Kalimantan Selatan",
  "Kabupaten Hulu Sungai Utara, Kalimantan Selatan",
  "Kabupaten Kotabaru, Kalimantan Selatan",
  "Kabupaten Tabalong, Kalimantan Selatan",
  "Kabupaten Tanah Bumbu, Kalimantan Selatan",
  "Kabupaten Tanah Laut, Kalimantan Selatan",
  "Kabupaten Tapin, Kalimantan Selatan",

  // Kalimantan Timur
  "Kota Samarinda, Kalimantan Timur",
  "Kota Balikpapan, Kalimantan Timur",
  "Kota Bontang, Kalimantan Timur",
  "Kabupaten Berau, Kalimantan Timur",
  "Kabupaten Kutai Barat, Kalimantan Timur",
  "Kabupaten Kutai Kartanegara, Kalimantan Timur",
  "Kabupaten Kutai Timur, Kalimantan Timur",
  "Kabupaten Paser, Kalimantan Timur",
  "Kabupaten Penajam Paser Utara, Kalimantan Timur",
  "Kabupaten Mahakam Ulu, Kalimantan Timur",

  // Kalimantan Utara
  "Kota Tarakan, Kalimantan Utara",
  "Kabupaten Bulungan, Kalimantan Utara",
  "Kabupaten Malinau, Kalimantan Utara",
  "Kabupaten Nunukan, Kalimantan Utara",
  "Kabupaten Tana Tidung, Kalimantan Utara",

  // Sulawesi Utara
  "Kota Manado, Sulawesi Utara",
  "Kota Bitung, Sulawesi Utara",
  "Kota Tomohon, Sulawesi Utara",
  "Kota Kotamobagu, Sulawesi Utara",
  "Kabupaten Bolaang Mongondow, Sulawesi Utara",
  "Kabupaten Bolaang Mongondow Selatan, Sulawesi Utara",
  "Kabupaten Bolaang Mongondow Timur, Sulawesi Utara",
  "Kabupaten Bolaang Mongondow Utara, Sulawesi Utara",
  "Kabupaten Kepulauan Sangihe, Sulawesi Utara",
  "Kabupaten Kepulauan Siau Tagulandang Biaro, Sulawesi Utara",
  "Kabupaten Kepulauan Talaud, Sulawesi Utara",
  "Kabupaten Minahasa, Sulawesi Utara",
  "Kabupaten Minahasa Selatan, Sulawesi Utara",
  "Kabupaten Minahasa Tenggara, Sulawesi Utara",
  "Kabupaten Minahasa Utara, Sulawesi Utara",

  // Gorontalo
  "Kota Gorontalo, Gorontalo",
  "Kabupaten Boalemo, Gorontalo",
  "Kabupaten Bone Bolango, Gorontalo",
  "Kabupaten Gorontalo, Gorontalo",
  "Kabupaten Gorontalo Utara, Gorontalo",
  "Kabupaten Pohuwato, Gorontalo",

  // Sulawesi Tengah
  "Kota Palu, Sulawesi Tengah",
  "Kabupaten Banggai, Sulawesi Tengah",
  "Kabupaten Banggai Kepulauan, Sulawesi Tengah",
  "Kabupaten Banggai Laut, Sulawesi Tengah",
  "Kabupaten Buol, Sulawesi Tengah",
  "Kabupaten Donggala, Sulawesi Tengah",
  "Kabupaten Morowali, Sulawesi Tengah",
  "Kabupaten Morowali Utara, Sulawesi Tengah",
  "Kabupaten Parigi Moutong, Sulawesi Tengah",
  "Kabupaten Poso, Sulawesi Tengah",
  "Kabupaten Sigi, Sulawesi Tengah",
  "Kabupaten Tojo Una-Una, Sulawesi Tengah",
  "Kabupaten Tolitoli, Sulawesi Tengah",

  // Sulawesi Barat
  "Kabupaten Majene, Sulawesi Barat",
  "Kabupaten Mamasa, Sulawesi Barat",
  "Kabupaten Mamuju, Sulawesi Barat",
  "Kabupaten Mamuju Tengah, Sulawesi Barat",
  "Kabupaten Pasangkayu, Sulawesi Barat",
  "Kabupaten Polewali Mandar, Sulawesi Barat",

  // Sulawesi Selatan
  "Kota Makassar, Sulawesi Selatan",
  "Kota Parepare, Sulawesi Selatan",
  "Kota Palopo, Sulawesi Selatan",
  "Kabupaten Bantaeng, Sulawesi Selatan",
  "Kabupaten Barru, Sulawesi Selatan",
  "Kabupaten Bone, Sulawesi Selatan",
  "Kabupaten Bulukumba, Sulawesi Selatan",
  "Kabupaten Enrekang, Sulawesi Selatan",
  "Kabupaten Gowa, Sulawesi Selatan",
  "Kabupaten Jeneponto, Sulawesi Selatan",
  "Kabupaten Kepulauan Selayar, Sulawesi Selatan",
  "Kabupaten Luwu, Sulawesi Selatan",
  "Kabupaten Luwu Timur, Sulawesi Selatan",
  "Kabupaten Luwu Utara, Sulawesi Selatan",
  "Kabupaten Maros, Sulawesi Selatan",
  "Kabupaten Pangkajene dan Kepulauan, Sulawesi Selatan",
  "Kabupaten Pinrang, Sulawesi Selatan",
  "Kabupaten Sidenreng Rappang, Sulawesi Selatan",
  "Kabupaten Sinjai, Sulawesi Selatan",
  "Kabupaten Soppeng, Sulawesi Selatan",
  "Kabupaten Takalar, Sulawesi Selatan",
  "Kabupaten Tana Toraja, Sulawesi Selatan",
  "Kabupaten Toraja Utara, Sulawesi Selatan",
  "Kabupaten Wajo, Sulawesi Selatan",

  // Sulawesi Tenggara
  "Kota Kendari, Sulawesi Tenggara",
  "Kota Baubau, Sulawesi Tenggara",
  "Kabupaten Bombana, Sulawesi Tenggara",
  "Kabupaten Buton, Sulawesi Tenggara",
  "Kabupaten Buton Selatan, Sulawesi Tenggara",
  "Kabupaten Buton Tengah, Sulawesi Tenggara",
  "Kabupaten Buton Utara, Sulawesi Tenggara",
  "Kabupaten Kolaka, Sulawesi Tenggara",
  "Kabupaten Kolaka Timur, Sulawesi Tenggara",
  "Kabupaten Kolaka Utara, Sulawesi Tenggara",
  "Kabupaten Konawe, Sulawesi Tenggara",
  "Kabupaten Konawe Kepulauan, Sulawesi Tenggara",
  "Kabupaten Konawe Selatan, Sulawesi Tenggara",
  "Kabupaten Konawe Utara, Sulawesi Tenggara",
  "Kabupaten Muna, Sulawesi Tenggara",
  "Kabupaten Muna Barat, Sulawesi Tenggara",
  "Kabupaten Wakatobi, Sulawesi Tenggara",

  // Maluku
  "Kota Ambon, Maluku",
  "Kota Tual, Maluku",
  "Kabupaten Buru, Maluku",
  "Kabupaten Buru Selatan, Maluku",
  "Kabupaten Kepulauan Aru, Maluku",
  "Kabupaten Maluku Barat Daya, Maluku",
  "Kabupaten Maluku Tengah, Maluku",
  "Kabupaten Maluku Tenggara, Maluku",
  "Kabupaten Seram Bagian Barat, Maluku",
  "Kabupaten Seram Bagian Timur, Maluku",

  // Maluku Utara
  "Kota Ternate, Maluku Utara",
  "Kota Tidore Kepulauan, Maluku Utara",
  "Kabupaten Halmahera Barat, Maluku Utara",
  "Kabupaten Halmahera Tengah, Maluku Utara",
  "Kabupaten Halmahera Utara, Maluku Utara",
  "Kabupaten Halmahera Selatan, Maluku Utara",
  "Kabupaten Halmahera Timur, Maluku Utara",
  "Kabupaten Kepulauan Sula, Maluku Utara",
  "Kabupaten Pulau Morotai, Maluku Utara",
  "Kabupaten Pulau Taliabu, Maluku Utara",

  // Papua
  "Kota Jayapura, Papua",
  "Kabupaten Biak Numfor, Papua",
  "Kabupaten Kepulauan Yapen, Papua",
  "Kabupaten Mamberamo Raya, Papua",
  "Kabupaten Sarmi, Papua",
  "Kabupaten Supiori, Papua",
  "Kabupaten Waropen, Papua",
  "Kabupaten Jayapura, Papua",

  // Papua Barat
  "Kabupaten Manokwari, Papua Barat",
  "Kabupaten Fakfak, Papua Barat",
  "Kabupaten Kaimana, Papua Barat",
  "Kabupaten Manokwari Selatan, Papua Barat",
  "Kabupaten Pegunungan Arfak, Papua Barat",
  "Kabupaten Teluk Bintuni, Papua Barat",
  "Kabupaten Teluk Wondama, Papua Barat",

  // Papua Selatan
  "Kabupaten Merauke, Papua Selatan",
  "Kabupaten Asmat, Papua Selatan",
  "Kabupaten Boven Digoel, Papua Selatan",
  "Kabupaten Mappi, Papua Selatan",

  // Papua Tengah
  "Kabupaten Nabire, Papua Tengah",
  "Kabupaten Mimika, Papua Tengah",
  "Kabupaten Dogiyai, Papua Tengah",
  "Kabupaten Intan Jaya, Papua Tengah",
  "Kabupaten Paniai, Papua Tengah",
  "Kabupaten Puncak, Papua Tengah",
  "Kabupaten Puncak Jaya, Papua Tengah",

  // Papua Pegunungan
  "Kabupaten Jayawijaya, Papua Pegunungan",
  "Kabupaten Lanny Jaya, Papua Pegunungan",
  "Kabupaten Mamberamo Tengah, Papua Pegunungan",
  "Kabupaten Nduga, Papua Pegunungan",
  "Kabupaten Pegunungan Bintang, Papua Pegunungan",
  "Kabupaten Tolikara, Papua Pegunungan",
  "Kabupaten Yalimo, Papua Pegunungan",
  "Kabupaten Yahukimo, Papua Pegunungan",

  // Papua Barat Daya
  "Kota Sorong, Papua Barat Daya",
  "Kabupaten Maybrat, Papua Barat Daya",
  "Kabupaten Raja Ampat, Papua Barat Daya",
  "Kabupaten Tambrauw, Papua Barat Daya",
  "Kabupaten Sorong Selatan, Papua Barat Daya",
  "Kabupaten Sorong, Papua Barat Daya"
)

@Keep
@IgnoreExtraProperties
data class BankAccount(
  val id: String = "",
  val bankName: String = "",
  val accountNumber: String = "",
  val accountHolder: String = ""
) {
  fun toMap(): Map<String, Any> = mapOf(
    "id" to id,
    "bankName" to bankName,
    "accountNumber" to accountNumber,
    "accountHolder" to accountHolder
  )
}

@Keep
@IgnoreExtraProperties
data class EWalletAccount(
  val id: String = "",
  val walletName: String = "",
  val accountNumber: String = "",
  val accountHolder: String = ""
) {
  fun toMap(): Map<String, Any> = mapOf(
    "id" to id,
    "walletName" to walletName,
    "accountNumber" to accountNumber,
    "accountHolder" to accountHolder
  )
}

@Keep
@IgnoreExtraProperties
data class RewardTierItem(
  val tierLevel: Int = 1,
  val threshold: Long = 500_000L,
  val bonusAmount: Long = 30_000L,
  val expiryDays: Long = 90L
) {
  fun toMap(): Map<String, Any> = mapOf(
    "tierLevel" to tierLevel,
    "threshold" to threshold,
    "bonusAmount" to bonusAmount,
    "expiryDays" to expiryDays
  )
}

@Keep
@IgnoreExtraProperties
data class RewardVoucher(
  val id: String = "",
  val customerId: String = "",
  val tierName: String = "",
  val bonusAmount: Long = 0L,
  val createdAtMillis: Long = 0L,
  val expiresAtMillis: Long = 0L,
  val usedAtMillis: Long = 0L,
  val status: String = "Tersedia", // Tersedia, Sudah Dipakai, Kadaluarsa
  val cycle: Int = 0
) {
  fun toMap(): Map<String, Any> = mapOf(
    "id" to id,
    "customerId" to customerId,
    "tierName" to tierName,
    "bonusAmount" to bonusAmount,
    "createdAtMillis" to createdAtMillis,
    "expiresAtMillis" to expiresAtMillis,
    "usedAtMillis" to usedAtMillis,
    "status" to status,
    "cycle" to cycle
  )
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val ownerAdminId: String = "",
  val ownerEmail: String = "",
  val ownerName: String = "",
  val businessName: String = "",
  val businessCategory: String = "",
  val phone: String = "",
  val city: String = "",
  val address: String = "",
  val defaultRentalUnit: String = "Hari",
  val cashbookRequired: Boolean = false,
  val defaultCashbookId: String = "",
  val qrisUri: String = "",
  val activePaymentMethods: List<String> = listOf("Tunai", "QRIS", "Transfer"),
  val bankAccounts: List<BankAccount> = emptyList(),
  val walletAccounts: List<EWalletAccount> = emptyList(),
  val rewardTiers: List<RewardTierItem> = emptyList(),
  val rewardAccumulation: Long = 0L,
  val receiptCustomPrefix: String = "TRX",
  val receiptNote: String = "",
  val receiptFooterMessage: String = "Terima Kasih Telah Menjadi Bagian Kami :)",
  val receiptHideLogo: Boolean = false,
  val receiptHideBusinessName: Boolean = false,
  val receiptHideAddress: Boolean = false,
  val receiptHideCashier: Boolean = false,
  val receiptHideCustomerName: Boolean = false,
  val receiptShowCustomerPhone: Boolean = true,
  val receiptLanguage: String = "Bahasa Indonesia",
  val receiptNumberFormat: String = "Default",
  val invoiceLogoUri: String = "",
  val invoiceSignatureUri: String = "",
  val invoiceNote: String = "",
  val invoiceHideLogo: Boolean = false,
  val invoiceHideBusinessName: Boolean = false,
  val invoiceHideAddress: Boolean = false,
  val invoiceHideCustomerName: Boolean = false,
  val invoiceShowCustomerPhone: Boolean = false,
  val invoiceShowPaidStamp: Boolean = true,
  val printerName: String = "",
  val printerPaperWidth: String = "58mm",
  val pointsEnabled: Boolean = false,
  val pointsPerRupiah: Long = 10000L,
  val pointsMinRedeem: Long = 100L,
  val pointsValidityDays: Long = 90L,
  val businessLogoUri: String = "",
  val receiptBannerUri: String = "",
  val qrisName: String = "",
  val operatingHours: String = "08:00 - 21:00 WIB",
  val reminderHoursBefore: Long = 3L,
  val reminderMessage: String = "Halo Kak {nama}, pengingat masa sewa perlengkapan di {usaha} akan segera berakhir.",
  val seededDemoData: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toCreateMap(uid: String): Map<String, Any> = mapOf(
    "userId" to uid,
    "ownerAdminId" to ownerAdminId.take(128),
    "ownerEmail" to ownerEmail.take(150),
    "ownerName" to ownerName.take(100),
    "businessName" to businessName.ifBlank { "Usaha Saya" }.take(100),
    "businessCategory" to businessCategory.take(80),
    "phone" to phone.take(30),
    "city" to city.take(100),
    "address" to address.take(300),
    "defaultRentalUnit" to safeRentUnit(defaultRentalUnit),
    "cashbookRequired" to cashbookRequired,
    "defaultCashbookId" to defaultCashbookId.take(128),
    "qrisUri" to qrisUri.take(150_000),
    "qrisName" to qrisName.take(100),
    "businessLogoUri" to businessLogoUri.take(150_000),
    "receiptBannerUri" to receiptBannerUri.take(150_000),
    "activePaymentMethods" to activePaymentMethods.take(15),
    "bankAccounts" to bankAccounts.map { it.toMap() },
    "walletAccounts" to walletAccounts.map { it.toMap() },
    "rewardTiers" to rewardTiers.map { it.toMap() },
    "receiptCustomPrefix" to receiptCustomPrefix.take(20),
    "receiptNote" to receiptNote.take(120),
    "receiptFooterMessage" to receiptFooterMessage.take(120),
    "receiptHideLogo" to receiptHideLogo,
    "receiptHideBusinessName" to receiptHideBusinessName,
    "receiptHideAddress" to receiptHideAddress,
    "receiptHideCashier" to receiptHideCashier,
    "receiptHideCustomerName" to receiptHideCustomerName,
    "receiptShowCustomerPhone" to receiptShowCustomerPhone,
    "receiptLanguage" to receiptLanguage.take(30),
    "receiptNumberFormat" to receiptNumberFormat.take(30),
    "invoiceLogoUri" to invoiceLogoUri.take(150_000),
    "invoiceSignatureUri" to invoiceSignatureUri.take(150_000),
    "invoiceNote" to invoiceNote.take(300),
    "invoiceHideLogo" to invoiceHideLogo,
    "invoiceHideBusinessName" to invoiceHideBusinessName,
    "invoiceHideAddress" to invoiceHideAddress,
    "invoiceHideCustomerName" to invoiceHideCustomerName,
    "invoiceShowCustomerPhone" to invoiceShowCustomerPhone,
    "invoiceShowPaidStamp" to invoiceShowPaidStamp,
    "printerName" to printerName.take(100),
    "printerPaperWidth" to printerPaperWidth.take(20),
    "pointsEnabled" to pointsEnabled,
    "pointsPerRupiah" to pointsPerRupiah.coerceIn(0L, 10_000_000L),
    "pointsMinRedeem" to pointsMinRedeem.coerceIn(0L, 100_000_000L),
    "pointsValidityDays" to pointsValidityDays.coerceIn(0L, 3650L),
    "operatingHours" to operatingHours.take(120),
    "reminderHoursBefore" to reminderHoursBefore.coerceIn(0L, 720L),
    "reminderMessage" to reminderMessage.take(400),
    "seededDemoData" to seededDemoData,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )
}

@Keep
@IgnoreExtraProperties
data class Category(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val imageKey: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PackagePriceItem(
  val duration: Long = 2L,
  val unit: String = "Hari",
  val price: Long = 0L
) {
  fun toMap(): Map<String, Any> = mapOf(
    "duration" to duration,
    "unit" to safeRentUnit(unit),
    "price" to price.coerceAtLeast(0L)
  )
}

@Keep
@IgnoreExtraProperties
data class Product(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val categoryId: String = "",
  val categoryName: String = "",
  val forRent: Boolean = true,
  val forSale: Boolean = false,
  val rentPrice: Long = 0L,
  val rentUnit: String = "Hari",
  val salePrice: Long = 0L,
  val costPrice: Long = 0L,
  val description: String = "",
  val useStock: Boolean = true,
  val stock: Long = 1L,
  val available: Boolean = true,
  val imageKey: String = "",
  val packagePrices: List<PackagePriceItem> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PackageComponentItem(
  val productId: String = "",
  val productName: String = "",
  val quantity: Long = 1L
) {
  fun toMap(): Map<String, Any> = mapOf(
    "productId" to productId,
    "productName" to productName,
    "quantity" to quantity.coerceAtLeast(1L)
  )
}

@Keep
@IgnoreExtraProperties
data class ProductPackage(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val description: String = "",
  val price: Long = 0L,
  val duration: Long = 1L,
  val rentUnit: String = "Hari",
  val itemNames: List<String> = emptyList(),
  val items: List<PackageComponentItem> = emptyList(),
  val available: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val phone: String = "",
  val address: String = "",
  val notes: String = "",
  val points: Long = 0L,
  val rewardAccumulation: Long = 0L,
  val rewardAccumulationBaseline: Long = 0L,
  val rewardCycle: Int = 0,
  val rewardResetAtMillis: Long = 0L,
  @get:PropertyName("isMember")
  @PropertyName("isMember")
  val isMember: Boolean = false,
  val rewardVouchers: List<RewardVoucher> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Employee(
  @DocumentId val id: String = "",
  val userId: String = "",
  val workspaceId: String = "",
  val name: String = "",
  val phone: String = "",
  val email: String = "",
  val role: String = "Kasir",
  val permissions: List<String> = emptyList(),
  val accessCodeHash: String = "",
  val active: Boolean = true,
  val approved: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Promo(
  @DocumentId val id: String = "",
  val userId: String = "",
  val code: String = "",
  val name: String = "",
  val discountType: String = "Nominal",
  val discountValue: Long = 0L,
  val minTransaction: Long = 0L,
  val transactionScope: String = "",
  val applyToRent: Boolean? = null,
  val applyToSale: Boolean? = null,
  val applyToMember: Boolean? = null,
  val applyToNewCustomer: Boolean? = null,
  val followerRequirement: String = "",
  val appliesTo: String = "Semua",
  val description: String = "",
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun effectiveApplyToRent(): Boolean {
    applyToRent?.let { return it }
    return when {
      transactionScope.contains("Sewa", ignoreCase = true) -> true
      transactionScope.equals("Jual", ignoreCase = true) -> false
      appliesTo.equals("Sewa Saja", ignoreCase = true) -> true
      else -> true
    }
  }

  fun effectiveApplyToSale(): Boolean {
    applyToSale?.let { return it }
    return when {
      transactionScope.contains("Jual", ignoreCase = true) -> true
      transactionScope.equals("Sewa", ignoreCase = true) -> false
      appliesTo.equals("Sewa Saja", ignoreCase = true) -> false
      else -> true
    }
  }

  fun effectiveApplyToMember(): Boolean {
    applyToMember?.let { return it }
    return !appliesTo.equals("Pelanggan Baru", ignoreCase = true)
  }

  fun effectiveApplyToNewCustomer(): Boolean {
    applyToNewCustomer?.let { return it }
    return !appliesTo.equals("Member", ignoreCase = true)
  }

  fun transactionScopeLabel(): String = when {
    effectiveApplyToRent() && effectiveApplyToSale() -> "Sewa & Jual"
    effectiveApplyToRent() -> "Sewa"
    effectiveApplyToSale() -> "Jual"
    else -> "Sewa & Jual"
  }

  fun customerScopeLabel(): String = when {
    effectiveApplyToMember() && effectiveApplyToNewCustomer() -> "Member & Pelanggan Baru"
    effectiveApplyToMember() -> "Member"
    effectiveApplyToNewCustomer() -> "Pelanggan Baru"
    else -> "Member & Pelanggan Baru"
  }
}

@Keep
@IgnoreExtraProperties
data class Cashbook(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val balance: Long = 0L,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CashEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val cashbookId: String = "",
  val cashbookName: String = "",
  val entryType: String = "Pemasukan",
  val title: String = "",
  val amount: Long = 0L,
  val category: String = "",
  val notes: String = "",
  val occurredAtMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionItem(
  val productId: String = "",
  val productName: String = "",
  val unitPrice: Long = 0L,
  val quantity: Long = 1L,
  val durationValue: Long = 1L,
  val rentUnit: String = "Hari",
  val discountAmount: Long = 0L,
  val notes: String = "",
  val lineTotal: Long = 0L,
  val imageKey: String = "",
  @get:PropertyName("isSale")
  @PropertyName("isSale")
  val isSale: Boolean = false,
  val componentItems: List<PackageComponentItem> = emptyList()
) {
  fun toMap(): Map<String, Any> = mapOf(
    "productId" to productId,
    "productName" to productName,
    "unitPrice" to unitPrice,
    "quantity" to quantity,
    "durationValue" to durationValue,
    "rentUnit" to safeRentUnit(rentUnit),
    "discountAmount" to discountAmount.coerceAtLeast(0L),
    "notes" to notes.take(200),
    "lineTotal" to lineTotal,
    "imageKey" to imageKey,
    "isSale" to isSale,
    "componentItems" to componentItems.map { it.toMap() }
  )
}

@Keep
@IgnoreExtraProperties
data class ExtraFee(
  val name: String = "",
  val amount: Long = 0L
) {
  fun toMap(): Map<String, Any> = mapOf(
    "name" to name,
    "amount" to amount
  )
}

@Keep
@IgnoreExtraProperties
data class RentalTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val receiptNumber: String = "",
  val saleOnly: Boolean = false,
  val customTimeEnabled: Boolean = false,
  val startMillis: Long = 0L,
  val endMillis: Long = 0L,
  val durationValue: Long = 1L,
  val rentUnit: String = "Hari",
  val customerId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val cashierName: String = "",
  val deliveryEnabled: Boolean = false,
  val paymentStatus: String = "Lunas",
  val transactionStatus: String = "Aktif",
  val paymentMethod: String = "Tunai",
  val paidAmount: Long = 0L,
  val cashbookId: String = "",
  val cashbookName: String = "",
  val collateralUri: String = "",
  val collateralName: String = "",
  val notes: String = "",
  val promoCode: String = "",
  val discountEnabled: Boolean = false,
  val discountType: String = "Nominal",
  val discountValue: Long = 0L,
  val subtotal: Long = 0L,
  val discountAmount: Long = 0L,
  val rewardVoucherId: String = "",
  val rewardLabel: String = "",
  val rewardDiscountAmount: Long = 0L,
  val stockDeducted: Boolean = false,
  val totalAmount: Long = 0L,
  val items: List<TransactionItem> = emptyList(),
  val extraFees: List<ExtraFee> = emptyList(),
  val deleted: Boolean = false,
  val deletedAtMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

fun computeTransactionRewardAmount(trx: RentalTransaction): Long {
  if (trx.deleted) return 0L
  if (trx.saleOnly) return 0L
  if (!trx.transactionStatus.equals("Selesai", ignoreCase = true)) return 0L
  if (!trx.paymentStatus.equals("Lunas", ignoreCase = true)) return 0L

  val rentalItemsTotal = trx.items
    .filter { !it.isSale && !it.rentUnit.equals("Item", ignoreCase = true) }
    .sumOf { it.lineTotal.coerceAtLeast(0L) }
  if (trx.items.isNotEmpty() && rentalItemsTotal == 0L) return 0L

  val nonDendaFeesTotal = trx.extraFees
    .filterNot { it.name.contains("denda", ignoreCase = true) }
    .sumOf { it.amount.coerceAtLeast(0L) }

  val baseAmount = if (trx.items.isNotEmpty()) {
    rentalItemsTotal + nonDendaFeesTotal
  } else {
    val dendaFeesTotal = trx.extraFees
      .filter { it.name.contains("denda", ignoreCase = true) }
      .sumOf { it.amount.coerceAtLeast(0L) }
    val raw = if (trx.subtotal > 0L) trx.subtotal else trx.totalAmount
    (raw - dendaFeesTotal).coerceAtLeast(0L)
  }

  val allItemsTotal = trx.items.sumOf { it.lineTotal.coerceAtLeast(0L) }
  val saleItemsTotal = (allItemsTotal - rentalItemsTotal).coerceAtLeast(0L)
  val totalDiscounts = trx.discountAmount.coerceAtLeast(0L) + trx.rewardDiscountAmount.coerceAtLeast(0L)
  val rentalDiscountShare = if (trx.items.isEmpty() || saleItemsTotal <= 0L || allItemsTotal <= 0L) {
    totalDiscounts
  } else {
    (totalDiscounts * rentalItemsTotal) / allItemsTotal
  }

  return (baseAmount - rentalDiscountShare).coerceAtLeast(0L)
}

private val MODEL_WIB_TZ: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

fun computeReturnDeadlineMillis(trx: RentalTransaction): Long {
  if (trx.rentUnit.equals("Menit", ignoreCase = true) || trx.rentUnit.equals("Jam", ignoreCase = true)) {
    return trx.endMillis
  }
  return Calendar.getInstance(MODEL_WIB_TZ).apply {
    timeInMillis = trx.endMillis
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
  }.timeInMillis
}

fun isTransactionOverdue(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Boolean {
  if (trx.deleted || trx.saleOnly) return false
  val activeOrAlmostOrLate = trx.transactionStatus.equals("Aktif", ignoreCase = true) ||
    trx.transactionStatus.equals("Hampir Selesai", ignoreCase = true) ||
    trx.transactionStatus.equals("Terlambat", ignoreCase = true)
  if (!activeOrAlmostOrLate) return false
  return nowMillis > computeReturnDeadlineMillis(trx)
}

fun isTransactionAlmostDue(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Boolean {
  if (trx.deleted || trx.saleOnly) return false
  val isActive = trx.transactionStatus.equals("Aktif", ignoreCase = true) ||
    trx.transactionStatus.equals("Hampir Selesai", ignoreCase = true)
  if (!isActive) return false
  val deadline = computeReturnDeadlineMillis(trx)
  return nowMillis <= deadline && (deadline - nowMillis) <= 3L * 3_600_000L
}

fun computeLateDays(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Long {
  if (!isTransactionOverdue(trx, nowMillis)) return 0L
  val endMidnightWib = Calendar.getInstance(MODEL_WIB_TZ).apply {
    timeInMillis = trx.endMillis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
  val todayMidnightWib = Calendar.getInstance(MODEL_WIB_TZ).apply {
    timeInMillis = nowMillis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
  val diffDays = ((todayMidnightWib - endMidnightWib + 43_200_000L) / 86_400_000L).coerceAtLeast(0L)
  return diffDays.coerceAtLeast(1L)
}

fun computeDailyRentalRate(trx: RentalTransaction): Long {
  if (trx.saleOnly) return 0L
  val rentalItems = trx.items.filter { !it.isSale && !it.rentUnit.equals("Item", ignoreCase = true) }
  if (rentalItems.isNotEmpty()) {
    return rentalItems.sumOf { item ->
      val itemDays = when (item.rentUnit) {
        "Pekan" -> item.durationValue.coerceAtLeast(1L) * 7L
        "Bulan" -> item.durationValue.coerceAtLeast(1L) * 30L
        else -> item.durationValue.coerceAtLeast(1L)
      }
      (item.lineTotal / itemDays).coerceAtLeast(0L)
    }.coerceAtLeast(0L)
  }
  val trxDays = when (trx.rentUnit) {
    "Pekan" -> trx.durationValue.coerceAtLeast(1L) * 7L
    "Bulan" -> trx.durationValue.coerceAtLeast(1L) * 30L
    else -> trx.durationValue.coerceAtLeast(1L)
  }
  val baseSub = (trx.subtotal - computeRecordedLatePenalty(trx)).coerceAtLeast(0L)
  return (baseSub / trxDays).coerceAtLeast(0L)
}

fun computeRecordedLatePenalty(trx: RentalTransaction): Long =
  trx.extraFees
    .filter { it.name.contains("denda", ignoreCase = true) }
    .sumOf { it.amount.coerceAtLeast(0L) }

fun computePendingAutoLatePenalty(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Long {
  val lateDays = computeLateDays(trx, nowMillis)
  if (lateDays <= 0L) return 0L
  val grossPenalty = lateDays * computeDailyRentalRate(trx)
  val recorded = computeRecordedLatePenalty(trx)
  return (grossPenalty - recorded).coerceAtLeast(0L)
}

fun computeTotalLatePenalty(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Long = computeRecordedLatePenalty(trx) + computePendingAutoLatePenalty(trx, nowMillis)

fun effectiveTotalWithPenalty(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Long = trx.totalAmount + computePendingAutoLatePenalty(trx, nowMillis)

fun effectiveRemainingAmount(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): Long = (effectiveTotalWithPenalty(trx, nowMillis) - trx.paidAmount).coerceAtLeast(0L)

fun effectivePaymentStatus(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): String {
  if (trx.deleted || trx.transactionStatus.equals("Dibatalkan", ignoreCase = true)) return trx.paymentStatus
  val remaining = effectiveRemainingAmount(trx, nowMillis)
  return when {
    remaining <= 0L && effectiveTotalWithPenalty(trx, nowMillis) > 0L -> "Lunas"
    remaining <= 0L -> safePaymentStatus(trx.paymentStatus)
    trx.paidAmount > 0L -> "Sebagian"
    else -> "Terhutang"
  }
}

fun matchesCustomerForReward(
  trx: RentalTransaction,
  customer: Customer
): Boolean {
  if (trx.customerId.isNotBlank()) {
    return trx.customerId == customer.id
  }
  return isSamePhone(trx.customerPhone, customer.phone)
}

fun computeCustomerLifetimeAccumulation(
  customer: Customer,
  transactions: List<RentalTransaction>
): Long {
  return transactions.filter { trx ->
    matchesCustomerForReward(trx, customer)
  }.sumOf { computeTransactionRewardAmount(it) }
}

fun computeCustomerCycleAccumulation(
  customer: Customer,
  transactions: List<RentalTransaction>
): Long {
  if (customer.rewardAccumulationBaseline > 0L || customer.rewardCycle > 0) {
    val lifetime = computeCustomerLifetimeAccumulation(customer, transactions)
    return (lifetime - customer.rewardAccumulationBaseline).coerceAtLeast(0L)
  }
  val resetAt = customer.rewardResetAtMillis
  return transactions.filter { trx ->
    if (!matchesCustomerForReward(trx, customer)) return@filter false
    if (resetAt > 0L) {
      val trxTime = trx.createdAt?.toDate()?.time ?: trx.startMillis
      if (trxTime <= resetAt) return@filter false
    }
    true
  }.sumOf { computeTransactionRewardAmount(it) }
}

fun isTierClaimedInCurrentCycle(customer: Customer?, tierLevel: Int): Boolean {
  if (customer == null) return false
  if (customer.rewardCycle > 0) {
    return customer.rewardVouchers.any { v ->
      val matchesTier = v.tierName.startsWith("Tier $tierLevel ") || v.tierName == "Tier $tierLevel"
      matchesTier && v.cycle == customer.rewardCycle
    }
  }
  val resetAt = customer.rewardResetAtMillis
  return customer.rewardVouchers.any { v ->
    val matchesTier = v.tierName.startsWith("Tier $tierLevel ") || v.tierName == "Tier $tierLevel"
    val inCurrentCycle = resetAt <= 0L || v.createdAtMillis > resetAt
    matchesTier && inCurrentCycle
  }
}

fun safeRentUnit(raw: String): String =
  if (raw in listOf("Menit", "Jam", "Hari", "Pekan", "Bulan", "Item")) raw else "Hari"

fun safePaymentStatus(raw: String): String =
  if (raw in listOf("Terhutang", "Sebagian", "Lunas")) raw else "Terhutang"

fun safeTransactionStatus(raw: String): String =
  if (raw in listOf("Booking", "Aktif", "Terlambat", "Selesai", "Dibatalkan")) raw else "Aktif"
