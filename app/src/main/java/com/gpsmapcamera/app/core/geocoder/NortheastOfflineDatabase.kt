package com.gpsmapcamera.app.core.geocoder

import com.gpsmapcamera.app.core.location.OpenLocationCode
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class NortheastPlace(
    val name: String,
    val city: String,
    val district: String,
    val state: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double
)

object NortheastOfflineDatabase {

    private val places = listOf(
        // =========================================================================
        // ASSAM : Guwahati Metropolitan (Dense Locality Nodes)
        // =========================================================================
        NortheastPlace("Kailashpur Rd, Jyotinagar, Noonmati", "Guwahati", "Kamrup Metropolitan", "Assam", "781021", 26.1926, 91.7928),
        NortheastPlace("Noonmati Sector 1", "Guwahati", "Kamrup Metropolitan", "Assam", "781020", 26.1985, 91.8021),
        NortheastPlace("Jyotinagar, Bamunimaidam", "Guwahati", "Kamrup Metropolitan", "Assam", "781021", 26.1865, 91.7892),
        NortheastPlace("Narengi, Forest Gate", "Guwahati", "Kamrup Metropolitan", "Assam", "781026", 26.1782, 91.8245),
        NortheastPlace("Chandmari, Guwahati Club", "Guwahati", "Kamrup Metropolitan", "Assam", "781003", 26.1892, 91.7766),
        NortheastPlace("Silpukhuri, Nabagraha", "Guwahati", "Kamrup Metropolitan", "Assam", "781003", 26.1881, 91.7645),
        NortheastPlace("Uzanbazar, Latasil", "Guwahati", "Kamrup Metropolitan", "Assam", "781001", 26.1915, 91.7523),
        NortheastPlace("Panbazar, Dighalipukhuri", "Guwahati", "Kamrup Metropolitan", "Assam", "781001", 26.1859, 91.7485),
        NortheastPlace("Paltan Bazaar, Railway Station", "Guwahati", "Kamrup Metropolitan", "Assam", "781008", 26.1802, 91.7512),
        NortheastPlace("Ulubari, GS Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781007", 26.1725, 91.7582),
        NortheastPlace("Bhangagarh, GMCH Hospital", "Guwahati", "Kamrup Metropolitan", "Assam", "781005", 26.1602, 91.7698),
        NortheastPlace("Christian Basti, GS Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781005", 26.1555, 91.7782),
        NortheastPlace("Ganeshguri, Dispur Flyover", "Guwahati", "Kamrup Metropolitan", "Assam", "781005", 26.1492, 91.7865),
        NortheastPlace("Dispur, Assam Secretariat", "Guwahati", "Kamrup Metropolitan", "Assam", "781006", 26.1420, 91.7898),
        NortheastPlace("Sarumotoria, Hengrabari", "Guwahati", "Kamrup Metropolitan", "Assam", "781036", 26.1472, 91.7888),
        NortheastPlace("Supermarket, Last Gate", "Guwahati", "Kamrup Metropolitan", "Assam", "781006", 26.1382, 91.7945),
        NortheastPlace("Six Mile, VIP Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781022", 26.1369, 91.8082),
        NortheastPlace("Six Mile Flyover, GS Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781022", 26.1355, 91.8075),
        NortheastPlace("Dwarandha, Six Mile", "Guwahati", "Kamrup Metropolitan", "Assam", "781022", 26.1335, 91.8095),
        NortheastPlace("Satgaon, Army Camp", "Guwahati", "Kamrup Metropolitan", "Assam", "781027", 26.1528, 91.8285),
        NortheastPlace("Satgaon Bazar, Narengi Rd", "Guwahati", "Kamrup Metropolitan", "Assam", "781027", 26.1502, 91.8242),
        NortheastPlace("Panjabari, Kalakshetra", "Guwahati", "Kamrup Metropolitan", "Assam", "781037", 26.1385, 91.8235),
        NortheastPlace("Baghorbori, Panjabari", "Guwahati", "Kamrup Metropolitan", "Assam", "781037", 26.1425, 91.8315),
        NortheastPlace("VIP Road, Chachal", "Guwahati", "Kamrup Metropolitan", "Assam", "781022", 26.1482, 91.8155),
        NortheastPlace("Patharquarry, VIP Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781071", 26.1685, 91.8285),
        NortheastPlace("Narengi Tiniali", "Guwahati", "Kamrup Metropolitan", "Assam", "781026", 26.1825, 91.8285),
        NortheastPlace("Bormotoria, Down Town", "Guwahati", "Kamrup Metropolitan", "Assam", "781006", 26.1398, 91.8025),
        NortheastPlace("Rukminigaon, Dispur", "Guwahati", "Kamrup Metropolitan", "Assam", "781022", 26.1388, 91.7985),
        NortheastPlace("Hengrabari, Public Health", "Guwahati", "Kamrup Metropolitan", "Assam", "781036", 26.1552, 91.7955),
        NortheastPlace("Kahilipara Colony", "Guwahati", "Kamrup Metropolitan", "Assam", "781019", 26.1455, 91.7655),
        NortheastPlace("Khanapara", "Guwahati", "Kamrup Metropolitan", "Assam", "781022", 26.1264, 91.8219),
        NortheastPlace("Beltola", "Guwahati", "Kamrup Metropolitan", "Assam", "781028", 26.1287, 91.7942),
        NortheastPlace("Jayanagar, Beltola", "Guwahati", "Kamrup Metropolitan", "Assam", "781028", 26.1245, 91.7985),
        NortheastPlace("Bhetapara", "Guwahati", "Kamrup Metropolitan", "Assam", "781028", 26.1173, 91.7865),
        NortheastPlace("Hatigaon", "Guwahati", "Kamrup Metropolitan", "Assam", "781038", 26.1345, 91.7891),
        NortheastPlace("Lalmati, Lokhra", "Guwahati", "Kamrup Metropolitan", "Assam", "781029", 26.1154, 91.7521),
        NortheastPlace("Lokhra Chariali, NH 27", "Guwahati", "Kamrup Metropolitan", "Assam", "781034", 26.1085, 91.7455),
        NortheastPlace("Sawkuchi, Lalmati", "Guwahati", "Kamrup Metropolitan", "Assam", "781034", 26.1185, 91.7615),
        NortheastPlace("ISBT Betkuchi, Garchuk", "Guwahati", "Kamrup Metropolitan", "Assam", "781035", 26.1245, 91.7182),
        NortheastPlace("Boragaon, NH 27", "Guwahati", "Kamrup Metropolitan", "Assam", "781033", 26.1385, 91.6985),
        NortheastPlace("Maligaon, NF Railway HQ", "Guwahati", "Kamrup Metropolitan", "Assam", "781011", 26.1601, 91.7012),
        NortheastPlace("Pandu, Port Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781012", 26.1725, 91.6885),
        NortheastPlace("Kamakhya Temple, Nilachal Hill", "Guwahati", "Kamrup Metropolitan", "Assam", "781010", 26.1664, 91.7056),
        NortheastPlace("Kamakhya Gate, Bharalumukh", "Guwahati", "Kamrup Metropolitan", "Assam", "781009", 26.1685, 91.7255),
        NortheastPlace("Fancy Bazaar, MG Road", "Guwahati", "Kamrup Metropolitan", "Assam", "781001", 26.1855, 91.7425),
        NortheastPlace("Sonapur, Kamrup Metro", "Sonapur", "Kamrup Metropolitan", "Assam", "782402", 26.1185, 91.9755),
        NortheastPlace("Khetri, Kamrup Metro", "Khetri", "Kamrup Metropolitan", "Assam", "782403", 26.1025, 92.0855),
        NortheastPlace("Chandrapur, Brahmaputra", "Chandrapur", "Kamrup Metropolitan", "Assam", "781150", 26.2155, 91.9125),
        NortheastPlace("Jalukbari, Gauhati University", "Guwahati", "Kamrup Metropolitan", "Assam", "781014", 26.1458, 91.6627),
        NortheastPlace("Borjhar, LGBI Airport", "Guwahati", "Kamrup", "Assam", "781015", 26.1061, 91.5859),
        NortheastPlace("North Guwahati, IIT Guwahati", "Guwahati", "Kamrup", "Assam", "781039", 26.1966, 91.7214),

        // =========================================================================
        // ASSAM : Kamrup Rural & Lower Assam Districts
        // =========================================================================
        NortheastPlace("Hajo", "Hajo", "Kamrup", "Assam", "781102", 26.2486, 91.5269),
        NortheastPlace("Mirza, Palasbari", "Mirza", "Kamrup", "Assam", "781125", 26.0886, 91.5222),
        NortheastPlace("Chaygaon, Boko", "Chaygaon", "Kamrup", "Assam", "781124", 26.0452, 91.2421),
        NortheastPlace("Baihata Chariali", "Baihata", "Kamrup", "Assam", "781381", 26.3475, 91.7136),
        NortheastPlace("Rangia Junction", "Rangia", "Kamrup", "Assam", "781354", 26.4719, 91.6289),
        NortheastPlace("Nalbari", "Nalbari", "Nalbari", "Assam", "781335", 26.4447, 91.4391),
        NortheastPlace("Tihu", "Tihu", "Nalbari", "Assam", "781371", 26.4952, 91.1782),
        NortheastPlace("Barpeta", "Barpeta", "Barpeta", "Assam", "781301", 26.3214, 91.0069),
        NortheastPlace("Barpeta Road", "Barpeta Road", "Barpeta", "Assam", "781315", 26.5000, 90.9667),
        NortheastPlace("Pathsala, Bajali", "Pathsala", "Bajali", "Assam", "781325", 26.4989, 91.1788),
        NortheastPlace("Bongaigaon", "Bongaigaon", "Bongaigaon", "Assam", "783380", 26.5024, 90.5532),
        NortheastPlace("Abhayapuri", "Abhayapuri", "Bongaigaon", "Assam", "783384", 26.3333, 90.6667),
        NortheastPlace("Kokrajhar", "Kokrajhar", "Kokrajhar", "Assam", "783370", 26.4014, 90.2714),
        NortheastPlace("Gossaigaon", "Gossaigaon", "Kokrajhar", "Assam", "783360", 26.4500, 89.9667),
        NortheastPlace("Kajalgaon", "Kajalgaon", "Chirang", "Assam", "783385", 26.5167, 90.5333),
        NortheastPlace("Mushalpur", "Mushalpur", "Baksa", "Assam", "781372", 26.5833, 91.4167),
        NortheastPlace("Tamulpur", "Tamulpur", "Tamulpur", "Assam", "781367", 26.6333, 91.5667),
        NortheastPlace("Goalpara", "Goalpara", "Goalpara", "Assam", "783101", 26.1724, 90.6247),
        NortheastPlace("Dudhnoi", "Dudhnoi", "Goalpara", "Assam", "783124", 25.9833, 90.7333),
        NortheastPlace("Dhubri", "Dhubri", "Dhubri", "Assam", "783301", 26.0207, 89.9744),
        NortheastPlace("Gauripur", "Gauripur", "Dhubri", "Assam", "783331", 26.0833, 89.9667),
        NortheastPlace("Bilasipara", "Bilasipara", "Dhubri", "Assam", "783348", 26.2333, 90.2333),
        NortheastPlace("Hatsingimari", "Hatsingimari", "South Salmara", "Assam", "783135", 25.6833, 89.8833),

        // =========================================================================
        // ASSAM : Central & North Bank Districts
        // =========================================================================
        NortheastPlace("Jorabat", "Jorabat", "Kamrup Metropolitan", "Assam", "781023", 26.1032, 91.8974),
        NortheastPlace("Jagiroad", "Jagiroad", "Morigaon", "Assam", "782410", 26.1215, 92.2152),
        NortheastPlace("Morigaon", "Morigaon", "Morigaon", "Assam", "782105", 26.2519, 92.3421),
        NortheastPlace("Nagaon", "Nagaon", "Nagaon", "Assam", "782001", 26.3466, 92.6840),
        NortheastPlace("Raha", "Raha", "Nagaon", "Assam", "782103", 26.2289, 92.5203),
        NortheastPlace("Hojai", "Hojai", "Hojai", "Assam", "782435", 26.0024, 92.8621),
        NortheastPlace("Lanka", "Lanka", "Hojai", "Assam", "782446", 25.9167, 92.9500),
        NortheastPlace("Kaliabor", "Kaliabor", "Nagaon", "Assam", "782137", 26.5492, 93.0232),
        NortheastPlace("Mangaldai", "Mangaldai", "Darrang", "Assam", "784125", 26.4358, 92.0305),
        NortheastPlace("Sipajhar", "Sipajhar", "Darrang", "Assam", "784145", 26.4167, 91.8833),
        NortheastPlace("Udalguri", "Udalguri", "Udalguri", "Assam", "784509", 26.7456, 92.0967),
        NortheastPlace("Tangla", "Tangla", "Udalguri", "Assam", "784521", 26.6500, 91.9167),
        NortheastPlace("Tezpur", "Tezpur", "Sonitpur", "Assam", "784001", 26.6528, 92.7926),
        NortheastPlace("Dhekiajuli", "Dhekiajuli", "Sonitpur", "Assam", "784110", 26.7000, 92.5000),
        NortheastPlace("Biswanath Chariali", "Biswanath", "Biswanath", "Assam", "784176", 26.7333, 93.1500),
        NortheastPlace("Gohpur", "Gohpur", "Biswanath", "Assam", "784168", 26.8833, 93.6333),
        NortheastPlace("North Lakhimpur", "North Lakhimpur", "Lakhimpur", "Assam", "787001", 27.2344, 94.1038),
        NortheastPlace("Bihpuria", "Bihpuria", "Lakhimpur", "Assam", "784161", 27.0333, 93.9000),
        NortheastPlace("Dhakuakhana", "Dhakuakhana", "Lakhimpur", "Assam", "787055", 27.2500, 94.4500),
        NortheastPlace("Dhemaji", "Dhemaji", "Dhemaji", "Assam", "787057", 27.4816, 94.5772),
        NortheastPlace("Silapathar", "Silapathar", "Dhemaji", "Assam", "787059", 27.5889, 94.7214),
        NortheastPlace("Jonai, Murkongselek", "Jonai", "Dhemaji", "Assam", "787060", 27.8333, 95.1667),

        // =========================================================================
        // ASSAM : Upper Assam Districts
        // =========================================================================
        NortheastPlace("Kohora, Kaziranga National Park", "Kaziranga", "Golaghat", "Assam", "785609", 26.5862, 93.4116),
        NortheastPlace("Bagori, Kaziranga", "Kaziranga", "Nagaon", "Assam", "782136", 26.5684, 93.3082),
        NortheastPlace("Bokakhat", "Bokakhat", "Golaghat", "Assam", "785612", 26.6190, 93.5937),
        NortheastPlace("Golaghat", "Golaghat", "Golaghat", "Assam", "785621", 26.5239, 93.9634),
        NortheastPlace("Dergaon", "Dergaon", "Golaghat", "Assam", "785614", 26.7022, 93.9745),
        NortheastPlace("Sarupathar", "Sarupathar", "Golaghat", "Assam", "785601", 26.1833, 93.8167),
        NortheastPlace("Jorhat", "Jorhat", "Jorhat", "Assam", "785001", 26.7509, 94.2037),
        NortheastPlace("Mariani", "Mariani", "Jorhat", "Assam", "785634", 26.6667, 94.3333),
        NortheastPlace("Teok", "Teok", "Jorhat", "Assam", "785112", 26.8488, 94.4259),
        NortheastPlace("Titabor", "Titabor", "Jorhat", "Assam", "785630", 26.6000, 94.2000),
        NortheastPlace("Majuli, Kamalabari", "Majuli", "Majuli", "Assam", "785104", 26.9602, 94.2127),
        NortheastPlace("Garmur, Majuli", "Majuli", "Majuli", "Assam", "785104", 26.9833, 94.2500),
        NortheastPlace("Sivasagar, Rang Ghar", "Sivasagar", "Sivasagar", "Assam", "785640", 26.9826, 94.6425),
        NortheastPlace("Nazira, ONGC", "Nazira", "Sivasagar", "Assam", "785685", 26.9167, 94.7333),
        NortheastPlace("Amguri", "Amguri", "Sivasagar", "Assam", "785680", 26.8167, 94.5333),
        NortheastPlace("Demow", "Demow", "Sivasagar", "Assam", "785662", 27.1333, 94.7500),
        NortheastPlace("Sonari, Charaideo Maidams", "Sonari", "Charaideo", "Assam", "785690", 27.0167, 95.0333),
        NortheastPlace("Moranhat", "Moranhat", "Charaideo", "Assam", "785670", 27.1884, 94.9287),
        NortheastPlace("Dibrugarh, Chowkidinghee", "Dibrugarh", "Dibrugarh", "Assam", "786001", 27.4728, 94.9120),
        NortheastPlace("Dibrugarh University", "Dibrugarh", "Dibrugarh", "Assam", "786004", 27.4521, 94.8982),
        NortheastPlace("Duliajan, Oil India HQ", "Duliajan", "Dibrugarh", "Assam", "786602", 27.3592, 95.3182),
        NortheastPlace("Naharkatia", "Naharkatia", "Dibrugarh", "Assam", "786610", 27.2833, 95.3333),
        NortheastPlace("Chabua", "Chabua", "Dibrugarh", "Assam", "786184", 27.4833, 95.1833),
        NortheastPlace("Tinsukia", "Tinsukia", "Tinsukia", "Assam", "786125", 27.4922, 95.3468),
        NortheastPlace("Digboi, Oldest Refinery", "Digboi", "Tinsukia", "Assam", "786171", 27.3820, 95.6267),
        NortheastPlace("Margherita", "Margherita", "Tinsukia", "Assam", "786181", 27.2882, 95.6811),
        NortheastPlace("Ledo, Stilwell Road", "Ledo", "Tinsukia", "Assam", "786182", 27.3015, 95.7389),
        NortheastPlace("Doomdooma", "Doomdooma", "Tinsukia", "Assam", "786151", 27.5683, 95.5433),
        NortheastPlace("Sadiya, Dhola-Sadiya Bridge", "Sadiya", "Tinsukia", "Assam", "786158", 27.8333, 95.6667),

        // =========================================================================
        // ASSAM : Hills & Barak Valley Districts
        // =========================================================================
        NortheastPlace("Diphu", "Diphu", "Karbi Anglong", "Assam", "782460", 25.8458, 93.4339),
        NortheastPlace("Bokajan", "Bokajan", "Karbi Anglong", "Assam", "782480", 26.0167, 93.7833),
        NortheastPlace("Hamren", "Hamren", "West Karbi Anglong", "Assam", "782486", 25.8667, 92.5667),
        NortheastPlace("Haflong Hill Station", "Haflong", "Dima Hasao", "Assam", "788819", 25.1764, 93.0181),
        NortheastPlace("Jatinga", "Jatinga", "Dima Hasao", "Assam", "788819", 25.1232, 93.0421),
        NortheastPlace("Umrangso", "Umrangso", "Dima Hasao", "Assam", "788931", 25.5167, 92.7833),
        NortheastPlace("Maibang", "Maibang", "Dima Hasao", "Assam", "788836", 25.3000, 93.1667),
        NortheastPlace("Silchar", "Silchar", "Cachar", "Assam", "788001", 24.8333, 92.7789),
        NortheastPlace("Silchar Medical College", "Silchar", "Cachar", "Assam", "788014", 24.7892, 92.7915),
        NortheastPlace("Karimganj", "Karimganj", "Karimganj", "Assam", "788710", 24.8649, 92.3593),
        NortheastPlace("Badarpur Junction", "Badarpur", "Karimganj", "Assam", "788806", 24.9000, 92.6000),
        NortheastPlace("Hailakandi", "Hailakandi", "Hailakandi", "Assam", "788151", 24.6833, 92.5667),

        // =========================================================================
        // MEGHALAYA : Khasi, Jaintia & Garo Hills
        // =========================================================================
        NortheastPlace("Police Bazar, Shillong", "Shillong", "East Khasi Hills", "Meghalaya", "793001", 25.5788, 91.8831),
        NortheastPlace("Laitumkhrah, Shillong", "Shillong", "East Khasi Hills", "Meghalaya", "793003", 25.5701, 91.8967),
        NortheastPlace("Mawlai, Shillong", "Shillong", "East Khasi Hills", "Meghalaya", "793008", 25.5969, 91.8745),
        NortheastPlace("Laban, Shillong", "Shillong", "East Khasi Hills", "Meghalaya", "793004", 25.5658, 91.8722),
        NortheastPlace("Shillong Peak", "Shillong", "East Khasi Hills", "Meghalaya", "793005", 25.5348, 91.8542),
        NortheastPlace("Elephant Falls", "Shillong", "East Khasi Hills", "Meghalaya", "793009", 25.5369, 91.8239),
        NortheastPlace("Umiam Lake, Barapani", "Barapani", "Ri-Bhoi", "Meghalaya", "793103", 25.6601, 91.9056),
        NortheastPlace("Umsning", "Umsning", "Ri-Bhoi", "Meghalaya", "793105", 25.7500, 91.8833),
        NortheastPlace("Nongpoh", "Nongpoh", "Ri-Bhoi", "Meghalaya", "793102", 25.9038, 91.8797),
        NortheastPlace("Byrnihat", "Byrnihat", "Ri-Bhoi", "Meghalaya", "793101", 26.0592, 91.8654),
        NortheastPlace("Cherrapunji, Sohra", "Cherrapunji", "East Khasi Hills", "Meghalaya", "793108", 25.2702, 91.7323),
        NortheastPlace("Nohkalikai Falls", "Cherrapunji", "East Khasi Hills", "Meghalaya", "793108", 25.2757, 91.6845),
        NortheastPlace("Mawsynram", "Mawsynram", "East Khasi Hills", "Meghalaya", "793113", 25.2974, 91.5839),
        NortheastPlace("Dawki, Umngot River", "Dawki", "West Jaintia Hills", "Meghalaya", "793109", 25.1873, 92.0163),
        NortheastPlace("Mawlynnong", "Mawlynnong", "East Khasi Hills", "Meghalaya", "793110", 25.2017, 91.9167),
        NortheastPlace("Laitlum Canyons", "Laitlum", "East Khasi Hills", "Meghalaya", "793015", 25.4745, 91.9082),
        NortheastPlace("Jowai", "Jowai", "West Jaintia Hills", "Meghalaya", "793150", 25.4489, 92.2036),
        NortheastPlace("Khliehriat", "Khliehriat", "East Jaintia Hills", "Meghalaya", "793200", 25.3524, 92.3684),
        NortheastPlace("Nongstoin", "Nongstoin", "West Khasi Hills", "Meghalaya", "793119", 25.5208, 91.2694),
        NortheastPlace("Mairang", "Mairang", "Eastern West Khasi Hills", "Meghalaya", "793120", 25.5604, 91.6369),
        NortheastPlace("Tura", "Tura", "West Garo Hills", "Meghalaya", "794001", 25.5144, 90.2032),
        NortheastPlace("Williamnagar", "Williamnagar", "East Garo Hills", "Meghalaya", "794111", 25.5978, 90.6172),
        NortheastPlace("Baghmara", "Baghmara", "South Garo Hills", "Meghalaya", "794102", 25.1972, 90.6389),
        NortheastPlace("Ampati", "Ampati", "South West Garo Hills", "Meghalaya", "794115", 25.4667, 89.9333),
        NortheastPlace("Resubelpara", "Resubelpara", "North Garo Hills", "Meghalaya", "794108", 25.9000, 90.6000),

        // =========================================================================
        // ARUNACHAL PRADESH : Valleys, Hills & Frontier Passes
        // =========================================================================
        NortheastPlace("Itanagar, Capital Complex", "Itanagar", "Papum Pare", "Arunachal Pradesh", "791111", 27.0844, 93.6053),
        NortheastPlace("Naharlagun", "Naharlagun", "Papum Pare", "Arunachal Pradesh", "791110", 27.1064, 93.6936),
        NortheastPlace("Nirjuli", "Nirjuli", "Papum Pare", "Arunachal Pradesh", "791109", 27.1333, 93.7500),
        NortheastPlace("Banderdewa", "Banderdewa", "Papum Pare", "Arunachal Pradesh", "791123", 27.1422, 93.8189),
        NortheastPlace("Tawang Monastery", "Tawang", "Tawang", "Arunachal Pradesh", "790104", 27.5861, 91.8594),
        NortheastPlace("Sela Pass", "Sela Pass", "Tawang", "Arunachal Pradesh", "790105", 27.5042, 92.1039),
        NortheastPlace("Dirang", "Dirang", "West Kameng", "Arunachal Pradesh", "790101", 27.3592, 92.2412),
        NortheastPlace("Bomdila", "Bomdila", "West Kameng", "Arunachal Pradesh", "790001", 27.2645, 92.4231),
        NortheastPlace("Bhalukpong", "Bhalukpong", "West Kameng", "Arunachal Pradesh", "790114", 27.0145, 92.6469),
        NortheastPlace("Ziro Valley", "Ziro", "Lower Subansiri", "Arunachal Pradesh", "791120", 27.5962, 93.8295),
        NortheastPlace("Daporijo", "Daporijo", "Upper Subansiri", "Arunachal Pradesh", "791122", 27.9892, 94.2201),
        NortheastPlace("Aalo (Along)", "Aalo", "West Siang", "Arunachal Pradesh", "791001", 28.1692, 94.8028),
        NortheastPlace("Pasighat", "Pasighat", "East Siang", "Arunachal Pradesh", "791102", 28.0665, 95.3268),
        NortheastPlace("Yingkiong", "Yingkiong", "Upper Siang", "Arunachal Pradesh", "791002", 28.6167, 94.9167),
        NortheastPlace("Roing", "Roing", "Lower Dibang Valley", "Arunachal Pradesh", "792110", 28.1408, 95.8364),
        NortheastPlace("Anini", "Anini", "Dibang Valley", "Arunachal Pradesh", "792101", 28.7833, 95.9000),
        NortheastPlace("Tezu", "Tezu", "Lohit", "Arunachal Pradesh", "792001", 27.9192, 96.1664),
        NortheastPlace("Namsai, Golden Pagoda", "Namsai", "Namsai", "Arunachal Pradesh", "792103", 27.6711, 95.8672),
        NortheastPlace("Changlang", "Changlang", "Changlang", "Arunachal Pradesh", "792120", 27.1264, 95.7333),
        NortheastPlace("Miao", "Miao", "Changlang", "Arunachal Pradesh", "792122", 27.4833, 96.2000),
        NortheastPlace("Khonsa", "Khonsa", "Tirap", "Arunachal Pradesh", "792130", 27.0175, 95.5089),
        NortheastPlace("Longding", "Longding", "Longding", "Arunachal Pradesh", "792131", 26.8667, 95.3167),
        NortheastPlace("Seppa", "Seppa", "East Kameng", "Arunachal Pradesh", "790102", 27.3500, 93.0333),
        NortheastPlace("Koloriang", "Koloriang", "Kurung Kumey", "Arunachal Pradesh", "791118", 27.9000, 93.3500),
        NortheastPlace("Hawai", "Hawai", "Anjaw", "Arunachal Pradesh", "792104", 27.8833, 96.8000),

        // =========================================================================
        // NAGALAND : Naga Hills & Valley Corridors
        // =========================================================================
        NortheastPlace("Kohima, Town Centre", "Kohima", "Kohima", "Nagaland", "797001", 25.6751, 94.1086),
        NortheastPlace("Kisama Heritage Village", "Kisama", "Kohima", "Nagaland", "797005", 25.6083, 94.1167),
        NortheastPlace("Dzukou Valley", "Dzukou", "Kohima", "Nagaland", "797002", 25.5601, 94.0672),
        NortheastPlace("Dimapur, Clock Tower", "Dimapur", "Dimapur", "Nagaland", "797112", 25.9095, 93.7266),
        NortheastPlace("Chümoukedima", "Chümoukedima", "Chümoukedima", "Nagaland", "797103", 25.8014, 93.7712),
        NortheastPlace("Mokokchung", "Mokokchung", "Mokokchung", "Nagaland", "798601", 26.3245, 94.5186),
        NortheastPlace("Wokha, Doyang", "Wokha", "Wokha", "Nagaland", "797111", 26.0989, 94.2612),
        NortheastPlace("Zunheboto", "Zunheboto", "Zunheboto", "Nagaland", "798620", 25.9667, 94.5167),
        NortheastPlace("Phek", "Phek", "Phek", "Nagaland", "797107", 25.6833, 94.4833),
        NortheastPlace("Pfütsero", "Pfütsero", "Phek", "Nagaland", "797107", 25.5683, 94.3167),
        NortheastPlace("Mon", "Mon", "Mon", "Nagaland", "798621", 26.7456, 95.0617),
        NortheastPlace("Tuensang", "Tuensang", "Tuensang", "Nagaland", "798612", 26.2833, 94.8333),
        NortheastPlace("Kiphire", "Kiphire", "Kiphire", "Nagaland", "798611", 25.8667, 94.7833),
        NortheastPlace("Longleng", "Longleng", "Longleng", "Nagaland", "798625", 26.4833, 94.8167),
        NortheastPlace("Peren", "Peren", "Peren", "Nagaland", "797101", 25.5167, 93.7333),

        // =========================================================================
        // MANIPUR : Imphal Valley, Hill Districts & Remote Villages (All 16 Districts)
        // =========================================================================
        // Imphal West
        NortheastPlace("Kangla Fort, Imphal", "Imphal", "Imphal West", "Manipur", "795001", 24.8089, 93.9421),
        NortheastPlace("Thangal Bazar, Imphal", "Imphal", "Imphal West", "Manipur", "795001", 24.8170, 93.9368),
        NortheastPlace("Lamphelpat, RIMS", "Imphal", "Imphal West", "Manipur", "795004", 24.8265, 93.9228),
        NortheastPlace("Singjamei, Imphal", "Imphal", "Imphal West", "Manipur", "795008", 24.7833, 93.9333),
        NortheastPlace("Langjing, Imphal", "Imphal", "Imphal West", "Manipur", "795113", 24.8135, 93.8925),
        NortheastPlace("Patsoi, NH 37", "Patsoi", "Imphal West", "Manipur", "795113", 24.8112, 93.8545),
        NortheastPlace("Tulihal, Imphal Airport", "Imphal", "Imphal West", "Manipur", "795140", 24.7600, 93.8967),
        NortheastPlace("Wangoi", "Wangoi", "Imphal West", "Manipur", "795009", 24.6562, 93.8895),
        NortheastPlace("Mayang Imphal", "Mayang Imphal", "Imphal West", "Manipur", "795132", 24.6142, 93.8768),
        NortheastPlace("Sekmai, NH 2", "Sekmai", "Imphal West", "Manipur", "795136", 24.9612, 93.8845),
        NortheastPlace("Lamsang", "Lamsang", "Imphal West", "Manipur", "795146", 24.8645, 93.8412),
        NortheastPlace("Samurou", "Samurou", "Imphal West", "Manipur", "795009", 24.6825, 93.9025),
        NortheastPlace("Hiyangthang", "Hiyangthang", "Imphal West", "Manipur", "795009", 24.7245, 93.9145),
        NortheastPlace("Khumbong", "Khumbong", "Imphal West", "Manipur", "795113", 24.8125, 93.8025),

        // Imphal East
        NortheastPlace("Porompat, JNIMS", "Imphal", "Imphal East", "Manipur", "795005", 24.8215, 93.9621),
        NortheastPlace("Khurai, Lamlong", "Imphal", "Imphal East", "Manipur", "795010", 24.8342, 93.9548),
        NortheastPlace("Chingmeirong, Mantripukhri", "Imphal", "Imphal East", "Manipur", "795002", 24.8445, 93.9435),
        NortheastPlace("Heingang", "Heingang", "Imphal East", "Manipur", "795002", 24.8685, 93.9512),
        NortheastPlace("Sawombung", "Sawombung", "Imphal East", "Manipur", "795010", 24.8695, 94.0185),
        NortheastPlace("Sagolmang", "Sagolmang", "Imphal East", "Manipur", "795114", 24.9485, 94.0412),
        NortheastPlace("Lamlai", "Lamlai", "Imphal East", "Manipur", "795010", 24.8412, 94.0845),
        NortheastPlace("Yaingangpokpi", "Yaingangpokpi", "Imphal East", "Manipur", "795145", 24.9185, 94.1385),
        NortheastPlace("Andro Heritage Village", "Andro", "Imphal East", "Manipur", "795149", 24.7325, 94.0485),
        NortheastPlace("Keirao Bitra", "Keirao", "Imphal East", "Manipur", "795008", 24.7545, 93.9885),
        NortheastPlace("Irong Chesaba", "Irong", "Imphal East", "Manipur", "795130", 24.7125, 93.9725),

        // Bishnupur
        NortheastPlace("Bishnupur Town", "Bishnupur", "Bishnupur", "Manipur", "795126", 24.6322, 93.7612),
        NortheastPlace("Moirang, INA Memorial", "Moirang", "Bishnupur", "Manipur", "795133", 24.4989, 93.7712),
        NortheastPlace("Nambol Bazar", "Nambol", "Bishnupur", "Manipur", "795134", 24.7145, 93.8385),
        NortheastPlace("Oinam", "Oinam", "Bishnupur", "Manipur", "795134", 24.6785, 93.8012),
        NortheastPlace("Ningthoukhong", "Ningthoukhong", "Bishnupur", "Manipur", "795126", 24.5765, 93.7685),
        NortheastPlace("Phubala", "Phubala", "Bishnupur", "Manipur", "795133", 24.5385, 93.7695),
        NortheastPlace("Thanga Island, Loktak Lake", "Thanga", "Bishnupur", "Manipur", "795133", 24.5245, 93.8285),
        NortheastPlace("Kumbi", "Kumbi", "Bishnupur", "Manipur", "795133", 24.4265, 93.7985),
        NortheastPlace("Kwakta", "Kwakta", "Bishnupur", "Manipur", "795133", 24.4385, 93.7412),

        // Thoubal & Kakching
        NortheastPlace("Thoubal Town", "Thoubal", "Thoubal", "Manipur", "795138", 24.6369, 93.9964),
        NortheastPlace("Lilong Bazar", "Lilong", "Thoubal", "Manipur", "795130", 24.7212, 93.9385),
        NortheastPlace("Yairipok", "Yairipok", "Thoubal", "Manipur", "795149", 24.6685, 94.0612),
        NortheastPlace("Wangjing", "Wangjing", "Thoubal", "Manipur", "795148", 24.5985, 94.0285),
        NortheastPlace("Heirok", "Heirok", "Thoubal", "Manipur", "795148", 24.5912, 94.0885),
        NortheastPlace("Khongjom War Memorial", "Khongjom", "Thoubal", "Manipur", "795148", 24.5465, 94.0245),
        NortheastPlace("Tentha", "Tentha", "Thoubal", "Manipur", "795138", 24.5685, 93.9785),
        NortheastPlace("Kakching Town", "Kakching", "Kakching", "Manipur", "795103", 24.4833, 93.9833),
        NortheastPlace("Pallel, NH 102", "Pallel", "Kakching", "Manipur", "795135", 24.4585, 94.0345),
        NortheastPlace("Waikhong", "Waikhong", "Kakching", "Manipur", "795103", 24.4045, 93.9512),
        NortheastPlace("Hiyanglam", "Hiyanglam", "Kakching", "Manipur", "795103", 24.4385, 93.9185),
        NortheastPlace("Sugnu", "Sugnu", "Kakching", "Manipur", "795101", 24.2945, 93.8845),

        // Churachandpur (Lamka)
        NortheastPlace("Churachandpur (Lamka)", "Churachandpur", "Churachandpur", "Manipur", "795128", 24.3333, 93.6833),
        NortheastPlace("Tuibong", "Churachandpur", "Churachandpur", "Manipur", "795128", 24.3495, 93.7045),
        NortheastPlace("Saikot", "Saikot", "Churachandpur", "Manipur", "795128", 24.3112, 93.7145),
        NortheastPlace("Kangvai", "Kangvai", "Churachandpur", "Manipur", "795128", 24.4145, 93.7112),
        NortheastPlace("Samulamlan", "Samulamlan", "Churachandpur", "Manipur", "795128", 24.4425, 93.6485),
        NortheastPlace("Henglep", "Henglep", "Churachandpur", "Manipur", "795128", 24.4625, 93.4512),
        NortheastPlace("Sangaikot", "Sangaikot", "Churachandpur", "Manipur", "795128", 24.2345, 93.7685),
        NortheastPlace("Singngat", "Singngat", "Churachandpur", "Manipur", "795139", 24.1425, 93.5685),
        NortheastPlace("Behiang Border", "Behiang", "Churachandpur", "Manipur", "795139", 24.0285, 93.4945),
        NortheastPlace("Suangdoh", "Suangdoh", "Churachandpur", "Manipur", "795139", 24.1185, 93.4045),
        NortheastPlace("Mualnuam", "Mualnuam", "Churachandpur", "Manipur", "795139", 24.2125, 93.3685),

        // Pherzawl (Remote Southwestern Hills)
        NortheastPlace("Pherzawl HQ", "Pherzawl", "Pherzawl", "Manipur", "795143", 24.2585, 93.1925),
        NortheastPlace("Thanlon", "Thanlon", "Pherzawl", "Manipur", "795143", 24.2812, 93.2985),
        NortheastPlace("Parbung", "Parbung", "Pherzawl", "Manipur", "795143", 24.2085, 93.1245),
        NortheastPlace("Tipaimukh", "Tipaimukh", "Pherzawl", "Manipur", "795143", 24.2345, 93.0212),
        NortheastPlace("Lungthulien", "Lungthulien", "Pherzawl", "Manipur", "795143", 24.1612, 93.2412),
        NortheastPlace("Vangai Range, Damdei", "Vangai", "Pherzawl", "Manipur", "795116", 24.5145, 93.1485),

        // Ukhrul & Kamjong (Remote Eastern Hills)
        NortheastPlace("Ukhrul, Hunphun", "Ukhrul", "Ukhrul", "Manipur", "795142", 25.1167, 94.3667),
        NortheastPlace("Shirui Peak", "Shirui", "Ukhrul", "Manipur", "795142", 25.1285, 94.4325),
        NortheastPlace("Hundung", "Hundung", "Ukhrul", "Manipur", "795142", 25.0685, 94.3412),
        NortheastPlace("Litan, Ukhrul Rd", "Litan", "Ukhrul", "Manipur", "795145", 24.9512, 94.2185),
        NortheastPlace("Talloi", "Talloi", "Ukhrul", "Manipur", "795142", 25.1985, 94.2812),
        NortheastPlace("Lungchong Maiphei", "Lungchong", "Ukhrul", "Manipur", "795142", 25.1845, 94.1812),
        NortheastPlace("Chingai", "Chingai", "Ukhrul", "Manipur", "795142", 25.3245, 94.4612),
        NortheastPlace("Nungbi Khullen", "Nungbi", "Ukhrul", "Manipur", "795142", 25.2485, 94.4145),
        NortheastPlace("Khangkhui Khullen", "Khangkhui", "Ukhrul", "Manipur", "795142", 25.0845, 94.4385),
        NortheastPlace("Jessami", "Jessami", "Ukhrul", "Manipur", "795142", 25.6385, 94.5445),
        NortheastPlace("Kamjong HQ", "Kamjong", "Kamjong", "Manipur", "795145", 24.8545, 94.5112),
        NortheastPlace("Shangshak", "Shangshak", "Kamjong", "Manipur", "795142", 24.9845, 94.3512),
        NortheastPlace("Phungyar", "Phungyar", "Kamjong", "Manipur", "795145", 24.9185, 94.3412),
        NortheastPlace("Kasom Khullen", "Kasom Khullen", "Kamjong", "Manipur", "795145", 24.7112, 94.2545),
        NortheastPlace("Chassad", "Chassad", "Kamjong", "Manipur", "795145", 24.7745, 94.5245),
        NortheastPlace("Sahamphung", "Sahamphung", "Kamjong", "Manipur", "795145", 24.9385, 94.5685),

        // Senapati & Kangpokpi (Northern Hills & NH 2)
        NortheastPlace("Senapati Town", "Senapati", "Senapati", "Manipur", "795106", 25.2667, 94.0167),
        NortheastPlace("Karong", "Karong", "Senapati", "Manipur", "795107", 25.3012, 94.0412),
        NortheastPlace("Maram Bazar", "Maram", "Senapati", "Manipur", "795105", 25.3985, 94.0945),
        NortheastPlace("Tadubi", "Tadubi", "Senapati", "Manipur", "795104", 25.4985, 94.1345),
        NortheastPlace("Mao Gate", "Mao", "Senapati", "Manipur", "795150", 25.5245, 94.1385),
        NortheastPlace("Songsong", "Songsong", "Senapati", "Manipur", "795150", 25.5012, 94.1645),
        NortheastPlace("Purul Akutpa", "Purul", "Senapati", "Manipur", "795104", 25.3885, 94.2412),
        NortheastPlace("Paomata", "Paomata", "Senapati", "Manipur", "795104", 25.4385, 94.2812),
        NortheastPlace("Laii", "Laii", "Senapati", "Manipur", "795104", 25.4945, 94.3412),
        NortheastPlace("Phaibung Khullen", "Phaibung", "Senapati", "Manipur", "795104", 25.3185, 94.2585),
        NortheastPlace("Willong", "Willong", "Senapati", "Manipur", "795105", 25.3685, 93.9285),
        NortheastPlace("Kangpokpi Town", "Kangpokpi", "Kangpokpi", "Manipur", "795129", 25.1500, 93.9667),
        NortheastPlace("Sapormeina", "Sapormeina", "Kangpokpi", "Manipur", "795107", 25.0745, 93.9245),
        NortheastPlace("Motbung", "Motbung", "Kangpokpi", "Manipur", "795107", 25.0085, 93.9085),
        NortheastPlace("Keithelmanbi", "Keithelmanbi", "Kangpokpi", "Manipur", "795129", 25.1185, 93.9412),
        NortheastPlace("Saikul", "Saikul", "Kangpokpi", "Manipur", "795118", 24.9945, 94.0345),
        NortheastPlace("Saitu Gamphazol", "Saitu", "Kangpokpi", "Manipur", "795107", 24.9985, 93.8412),
        NortheastPlace("T Waichong", "Waichong", "Kangpokpi", "Manipur", "795129", 25.2185, 93.7485),
        NortheastPlace("Champhai, Kangpokpi", "Champhai", "Kangpokpi", "Manipur", "795129", 25.1045, 93.8612),
        NortheastPlace("Island Block", "Island", "Kangpokpi", "Manipur", "795118", 25.0912, 94.1045),

        // Tamenglong & Noney (Remote Western Hills)
        NortheastPlace("Tamenglong HQ", "Tamenglong", "Tamenglong", "Manipur", "795141", 24.9833, 93.5000),
        NortheastPlace("Tamei", "Tamei", "Tamenglong", "Manipur", "795125", 25.1845, 93.6612),
        NortheastPlace("Tousem", "Tousem", "Tamenglong", "Manipur", "795141", 25.0785, 93.2645),
        NortheastPlace("Oinamlong", "Oinamlong", "Tamenglong", "Manipur", "795141", 24.8945, 93.3145),
        NortheastPlace("Magulong", "Magulong", "Tamenglong", "Manipur", "795125", 25.2585, 93.5145),
        NortheastPlace("Azuram", "Azuram", "Tamenglong", "Manipur", "795141", 24.9812, 93.3812),
        NortheastPlace("Noney (Longmai)", "Noney", "Noney", "Manipur", "795159", 24.8612, 93.6185),
        NortheastPlace("Nungba", "Nungba", "Noney", "Manipur", "795147", 24.7545, 93.4245),
        NortheastPlace("Khoupum Valley", "Khoupum", "Noney", "Manipur", "795147", 24.6612, 93.5385),
        NortheastPlace("Haochong", "Haochong", "Noney", "Manipur", "795159", 24.9185, 93.6345),
        NortheastPlace("Tupul", "Tupul", "Noney", "Manipur", "795159", 24.8245, 93.6712),
        NortheastPlace("Awangkhul", "Awangkhul", "Noney", "Manipur", "795159", 24.8112, 93.5145),
        NortheastPlace("Kotlen", "Kotlen", "Noney", "Manipur", "795113", 24.8285, 93.7485),

        // Chandel & Tengnoupal (Southeastern Border Hills)
        NortheastPlace("Chandel HQ", "Chandel", "Chandel", "Manipur", "795127", 24.3167, 94.0000),
        NortheastPlace("Chakpikarong", "Chakpikarong", "Chandel", "Manipur", "795102", 24.1945, 93.9045),
        NortheastPlace("Sajik Tampak", "Sajik Tampak", "Chandel", "Manipur", "795102", 24.0412, 93.8612),
        NortheastPlace("Khengjoy", "Khengjoy", "Chandel", "Manipur", "795127", 24.1485, 94.0412),
        NortheastPlace("Kana Valley, Molcham", "Molcham", "Chandel", "Manipur", "795127", 24.0645, 94.0845),
        NortheastPlace("Mombi", "Mombi", "Chandel", "Manipur", "795102", 24.1845, 93.9612),
        NortheastPlace("Tengnoupal HQ", "Tengnoupal", "Tengnoupal", "Manipur", "795131", 24.3845, 94.1512),
        NortheastPlace("Moreh Border Town", "Moreh", "Tengnoupal", "Manipur", "795131", 24.2503, 94.3056),
        NortheastPlace("Khudengthabi", "Khudengthabi", "Tengnoupal", "Manipur", "795131", 24.3185, 94.2345),
        NortheastPlace("Machi", "Machi", "Tengnoupal", "Manipur", "795135", 24.5185, 94.1245),
        NortheastPlace("Kwatha", "Kwatha", "Tengnoupal", "Manipur", "795131", 24.3345, 94.2745),

        // Jiribam (Western Gateway)
        NortheastPlace("Jiribam Town", "Jiribam", "Jiribam", "Manipur", "795116", 24.8000, 93.1167),
        NortheastPlace("Borobekra", "Borobekra", "Jiribam", "Manipur", "795116", 24.6485, 93.1245),
        NortheastPlace("Jirighat", "Jirighat", "Jiribam", "Manipur", "795116", 24.8145, 93.1045),
        NortheastPlace("Jakuradhor", "Jakuradhor", "Jiribam", "Manipur", "795116", 24.6885, 93.1485),
        NortheastPlace("Uchathol", "Uchathol", "Jiribam", "Manipur", "795116", 24.7545, 93.1412),
        NortheastPlace("Latingkhal", "Latingkhal", "Jiribam", "Manipur", "795116", 24.7145, 93.1845),

        // =========================================================================
        // MIZORAM : Ridges & Border Hills
        // =========================================================================
        NortheastPlace("Bara Bazar, Aizawl", "Aizawl", "Aizawl", "Mizoram", "796001", 23.7271, 92.7176),
        NortheastPlace("Khatla, Aizawl", "Aizawl", "Aizawl", "Mizoram", "796001", 23.7182, 92.7154),
        NortheastPlace("Kulikawn, Aizawl", "Aizawl", "Aizawl", "Mizoram", "796005", 23.6985, 92.7212),
        NortheastPlace("Bawngkawn, Aizawl", "Aizawl", "Aizawl", "Mizoram", "796014", 23.7541, 92.7389),
        NortheastPlace("Lengpui Airport", "Lengpui", "Mamit", "Mizoram", "796422", 23.8408, 92.6247),
        NortheastPlace("Lunglei", "Lunglei", "Lunglei", "Mizoram", "796701", 22.8833, 92.7333),
        NortheastPlace("Champhai", "Champhai", "Champhai", "Mizoram", "796321", 23.4756, 93.3283),
        NortheastPlace("Kolasib", "Kolasib", "Kolasib", "Mizoram", "796081", 24.2244, 92.6789),
        NortheastPlace("Vairengte", "Vairengte", "Kolasib", "Mizoram", "796101", 24.5000, 92.7667),
        NortheastPlace("Serchhip", "Serchhip", "Serchhip", "Mizoram", "796181", 23.3411, 92.8503),
        NortheastPlace("Lawngtlai", "Lawngtlai", "Lawngtlai", "Mizoram", "796891", 22.5333, 92.9000),
        NortheastPlace("Siaha", "Siaha", "Siaha", "Mizoram", "796901", 22.4833, 92.9833),
        NortheastPlace("Mamit", "Mamit", "Mamit", "Mizoram", "796441", 23.9333, 92.4833),

        // =========================================================================
        // TRIPURA : Plains & Hill Ranges
        // =========================================================================
        NortheastPlace("Agartala, Capital Complex", "Agartala", "West Tripura", "Tripura", "799001", 23.8315, 91.2868),
        NortheastPlace("Battala, Agartala", "Agartala", "West Tripura", "Tripura", "799001", 23.8267, 91.2754),
        NortheastPlace("MBB Airport, Agartala", "Agartala", "West Tripura", "Tripura", "799009", 23.8864, 91.2405),
        NortheastPlace("Udaipur, Tripureswari Temple", "Udaipur", "Gomati", "Tripura", "799120", 23.5333, 91.4833),
        NortheastPlace("Dharmanagar", "Dharmanagar", "North Tripura", "Tripura", "799250", 24.3739, 92.1645),
        NortheastPlace("Kailashahar, Unakoti", "Kailashahar", "Unakoti", "Tripura", "799277", 24.3292, 92.0089),
        NortheastPlace("Ambassa", "Ambassa", "Dhalai", "Tripura", "799289", 23.9167, 91.8500),
        NortheastPlace("Khowai", "Khowai", "Khowai", "Tripura", "799201", 24.0667, 91.6000),
        NortheastPlace("Belonia", "Belonia", "South Tripura", "Tripura", "799155", 23.2500, 91.4500),
        NortheastPlace("Sabroom", "Sabroom", "South Tripura", "Tripura", "799145", 23.0000, 91.7000),
        NortheastPlace("Bishalgarh", "Bishalgarh", "Sepahijala", "Tripura", "799102", 23.6833, 91.3167),
        NortheastPlace("Jampui Hills", "Jampui Hills", "North Tripura", "Tripura", "799269", 23.9667, 92.2667),

        // =========================================================================
        // SIKKIM : Himalayan Valleys & Passes
        // =========================================================================
        NortheastPlace("MG Marg, Gangtok", "Gangtok", "East Sikkim", "Sikkim", "737101", 27.3314, 88.6138),
        NortheastPlace("Deorali, Gangtok", "Gangtok", "East Sikkim", "Sikkim", "737102", 27.3182, 88.6085),
        NortheastPlace("Tadong, Gangtok", "Gangtok", "East Sikkim", "Sikkim", "737102", 27.3095, 88.6012),
        NortheastPlace("Rumtek Monastery", "Rumtek", "East Sikkim", "Sikkim", "737135", 27.3000, 88.5500),
        NortheastPlace("Namchi, Char Dham", "Namchi", "South Sikkim", "Sikkim", "737126", 27.1667, 88.3500),
        NortheastPlace("Ravangla, Buddha Park", "Ravangla", "South Sikkim", "Sikkim", "737139", 27.3083, 88.3639),
        NortheastPlace("Jorethang", "Jorethang", "South Sikkim", "Sikkim", "737121", 27.1167, 88.3000),
        NortheastPlace("Pelling", "Pelling", "West Sikkim", "Sikkim", "737113", 27.3000, 88.2333),
        NortheastPlace("Geyzing", "Geyzing", "West Sikkim", "Sikkim", "737111", 27.2833, 88.2500),
        NortheastPlace("Mangan", "Mangan", "North Sikkim", "Sikkim", "737116", 27.5000, 88.5333),
        NortheastPlace("Lachung, Yumthang Valley", "Lachung", "North Sikkim", "Sikkim", "737120", 27.6892, 88.7456),
        NortheastPlace("Lachen", "Lachen", "North Sikkim", "Sikkim", "737120", 27.7167, 88.5500),
        NortheastPlace("Pakyong Airport", "Pakyong", "Pakyong", "Sikkim", "737106", 27.2333, 88.5833),
        NortheastPlace("Rangpo Border", "Rangpo", "Pakyong", "Sikkim", "737132", 27.1764, 88.5312),
        NortheastPlace("Singtam", "Singtam", "East Sikkim", "Sikkim", "737134", 27.2333, 88.5000),

        // =========================================================================
        // NORTH BENGAL / FOOTHILLS GATEWAY
        // =========================================================================
        NortheastPlace("Siliguri, Sevoke Road", "Siliguri", "Darjeeling", "West Bengal", "734001", 26.7271, 88.3953),
        NortheastPlace("Bagdogra Airport", "Bagdogra", "Darjeeling", "West Bengal", "734014", 26.6812, 88.3286),
        NortheastPlace("Darjeeling Mall", "Darjeeling", "Darjeeling", "West Bengal", "734101", 27.0410, 88.2663),
        NortheastPlace("Kalimpong", "Kalimpong", "Kalimpong", "West Bengal", "734301", 27.0667, 88.4667),
        NortheastPlace("Alipurduar", "Alipurduar", "Alipurduar", "West Bengal", "736121", 26.4919, 89.5272),
        NortheastPlace("Cooch Behar", "Cooch Behar", "Cooch Behar", "West Bengal", "736101", 26.3239, 89.4510),

        // =========================================================================
        // DELHI (NCT of Delhi) : Comprehensive Geospatial Grid Across All 11 Districts
        // =========================================================================
        // Central Delhi & Old Delhi
        NortheastPlace("Connaught Place, Rajiv Chowk", "New Delhi", "Central Delhi", "Delhi", "110001", 28.6304, 77.2177),
        NortheastPlace("Karol Bagh, Ajmal Khan Road", "Delhi", "Central Delhi", "Delhi", "110005", 28.6517, 77.1906),
        NortheastPlace("Paharganj, New Delhi Railway Station", "New Delhi", "Central Delhi", "Delhi", "110055", 28.6433, 77.2144),
        NortheastPlace("Daryaganj, Delhi Gate", "Delhi", "Central Delhi", "Delhi", "110002", 28.6425, 77.2415),
        NortheastPlace("Rajendra Nagar", "Delhi", "Central Delhi", "Delhi", "110060", 28.6412, 77.1815),
        NortheastPlace("Patel Nagar", "Delhi", "Central Delhi", "Delhi", "110008", 28.6534, 77.1685),

        // New Delhi
        NortheastPlace("India Gate, Kartavya Path", "New Delhi", "New Delhi", "Delhi", "110001", 28.6129, 77.2295),
        NortheastPlace("Chanakyapuri, Diplomatic Enclave", "New Delhi", "New Delhi", "Delhi", "110021", 28.5956, 77.1855),
        NortheastPlace("Barakhamba Road, Mandi House", "New Delhi", "New Delhi", "Delhi", "110001", 28.6254, 77.2341),
        NortheastPlace("Khan Market", "New Delhi", "New Delhi", "Delhi", "110003", 28.6001, 77.2272),
        NortheastPlace("Lodhi Colony, Lodhi Road", "New Delhi", "New Delhi", "Delhi", "110003", 28.5882, 77.2235),
        NortheastPlace("Rashtrapati Bhavan, Central Vista", "New Delhi", "New Delhi", "Delhi", "110004", 28.6143, 77.1994),
        NortheastPlace("Sarojini Nagar", "New Delhi", "New Delhi", "Delhi", "110023", 28.5752, 77.1985),
        NortheastPlace("AIIMS, Ansari Nagar", "New Delhi", "New Delhi", "Delhi", "110029", 28.5672, 77.2100),
        NortheastPlace("Jor Bagh, Safdarjung", "New Delhi", "New Delhi", "Delhi", "110003", 28.5835, 77.2125),

        // South Delhi
        NortheastPlace("Hauz Khas, Aurobindo Marg", "New Delhi", "South Delhi", "Delhi", "110016", 28.5494, 77.2001),
        NortheastPlace("Saket, Select Citywalk", "New Delhi", "South Delhi", "Delhi", "110017", 28.5245, 77.2185),
        NortheastPlace("Greater Kailash 1, M-Block", "New Delhi", "South Delhi", "Delhi", "110048", 28.5482, 77.2345),
        NortheastPlace("Greater Kailash 2", "New Delhi", "South Delhi", "Delhi", "110048", 28.5345, 77.2412),
        NortheastPlace("Malviya Nagar", "New Delhi", "South Delhi", "Delhi", "110017", 28.5365, 77.2085),
        NortheastPlace("Green Park", "New Delhi", "South Delhi", "Delhi", "110016", 28.5585, 77.2032),
        NortheastPlace("South Extension", "New Delhi", "South Delhi", "Delhi", "110049", 28.5702, 77.2225),
        NortheastPlace("Lajpat Nagar, Central Market", "New Delhi", "South Delhi", "Delhi", "110024", 28.5685, 77.2435),
        NortheastPlace("Mehrauli, Qutub Minar", "New Delhi", "South Delhi", "Delhi", "110030", 28.5245, 77.1855),
        NortheastPlace("Vasant Kunj, Nelson Mandela Marg", "New Delhi", "South Delhi", "Delhi", "110070", 28.5295, 77.1525),
        NortheastPlace("Vasant Vihar", "New Delhi", "South Delhi", "Delhi", "110057", 28.5595, 77.1612),
        NortheastPlace("RK Puram, Sector 1", "New Delhi", "South Delhi", "Delhi", "110022", 28.5685, 77.1785),

        // South East Delhi
        NortheastPlace("Okhla Industrial Area Phase 3", "New Delhi", "South East Delhi", "Delhi", "110020", 28.5412, 77.2715),
        NortheastPlace("Nehru Place, IT Market", "New Delhi", "South East Delhi", "Delhi", "110019", 28.5495, 77.2525),
        NortheastPlace("Kalkaji", "New Delhi", "South East Delhi", "Delhi", "110019", 28.5385, 77.2585),
        NortheastPlace("Ashram Chowk, Mathura Road", "New Delhi", "South East Delhi", "Delhi", "110014", 28.5715, 77.2612),
        NortheastPlace("Jamia Nagar, Okhla", "New Delhi", "South East Delhi", "Delhi", "110025", 28.5612, 77.2885),
        NortheastPlace("Sarita Vihar", "New Delhi", "South East Delhi", "Delhi", "110076", 28.5295, 77.2915),
        NortheastPlace("Badarpur Border", "New Delhi", "South East Delhi", "Delhi", "110044", 28.5025, 77.3015),
        NortheastPlace("Jasola Vihar", "New Delhi", "South East Delhi", "Delhi", "110025", 28.5385, 77.2885),

        // West Delhi
        NortheastPlace("Rajouri Garden, Main Market", "Delhi", "West Delhi", "Delhi", "110027", 28.6485, 77.1215),
        NortheastPlace("Punjabi Bagh", "Delhi", "West Delhi", "Delhi", "110026", 28.6685, 77.1315),
        NortheastPlace("Janakpuri District Centre", "New Delhi", "West Delhi", "Delhi", "110058", 28.6285, 77.0815),
        NortheastPlace("Tilak Nagar", "Delhi", "West Delhi", "Delhi", "110018", 28.6385, 77.0985),
        NortheastPlace("Vikaspuri", "New Delhi", "West Delhi", "Delhi", "110018", 28.6385, 77.0685),
        NortheastPlace("Paschim Vihar", "Delhi", "West Delhi", "Delhi", "110063", 28.6685, 77.0985),
        NortheastPlace("Uttam Nagar", "Delhi", "West Delhi", "Delhi", "110059", 28.6215, 77.0585),

        // South West Delhi
        NortheastPlace("Dwarka Sector 6", "New Delhi", "South West Delhi", "Delhi", "110075", 28.5885, 77.0615),
        NortheastPlace("Dwarka Sector 10, Metro Station", "New Delhi", "South West Delhi", "Delhi", "110075", 28.5815, 77.0585),
        NortheastPlace("Dwarka Sector 12", "New Delhi", "South West Delhi", "Delhi", "110078", 28.5915, 77.0415),
        NortheastPlace("Dwarka Sector 21", "New Delhi", "South West Delhi", "Delhi", "110077", 28.5525, 77.0585),
        NortheastPlace("Palam, Manglapuri", "New Delhi", "South West Delhi", "Delhi", "110045", 28.5885, 77.0885),
        NortheastPlace("Delhi Cantt", "New Delhi", "South West Delhi", "Delhi", "110010", 28.5985, 77.1315),
        NortheastPlace("Mahipalpur, Aerocity", "New Delhi", "South West Delhi", "Delhi", "110037", 28.5485, 77.1215),
        NortheastPlace("IGI Airport Terminal 3", "New Delhi", "South West Delhi", "Delhi", "110037", 28.5562, 77.0855),
        NortheastPlace("IGI Airport Terminal 1", "New Delhi", "South West Delhi", "Delhi", "110037", 28.5685, 77.1185),
        NortheastPlace("Najafgarh", "Delhi", "South West Delhi", "Delhi", "110043", 28.6085, 76.9815),

        // North Delhi
        NortheastPlace("Civil Lines", "Delhi", "North Delhi", "Delhi", "110054", 28.6785, 77.2215),
        NortheastPlace("Kashmere Gate ISBT", "Delhi", "North Delhi", "Delhi", "110006", 28.6685, 77.2315),
        NortheastPlace("Chandni Chowk, Red Fort", "Delhi", "North Delhi", "Delhi", "110006", 28.6562, 77.2385),
        NortheastPlace("Sadar Bazar", "Delhi", "North Delhi", "Delhi", "110006", 28.6545, 77.2115),
        NortheastPlace("Delhi University North Campus", "Delhi", "North Delhi", "Delhi", "110007", 28.6885, 77.2085),
        NortheastPlace("Kamla Nagar", "Delhi", "North Delhi", "Delhi", "110007", 28.6815, 77.2015),
        NortheastPlace("Model Town", "Delhi", "North Delhi", "Delhi", "110009", 28.7015, 77.1915),
        NortheastPlace("Azadpur Mandi", "Delhi", "North Delhi", "Delhi", "110033", 28.7185, 77.1785),
        NortheastPlace("Burari", "Delhi", "North Delhi", "Delhi", "110084", 28.7515, 77.1985),
        NortheastPlace("Alipur", "Delhi", "North Delhi", "Delhi", "110036", 28.7985, 77.1315),
        NortheastPlace("Narela", "Delhi", "North Delhi", "Delhi", "110040", 28.8515, 77.0915),

        // North West Delhi
        NortheastPlace("Rohini Sector 3", "Delhi", "North West Delhi", "Delhi", "110085", 28.7015, 77.1185),
        NortheastPlace("Rohini Sector 7", "Delhi", "North West Delhi", "Delhi", "110085", 28.7085, 77.1215),
        NortheastPlace("Rohini Sector 9", "Delhi", "North West Delhi", "Delhi", "110085", 28.7185, 77.1315),
        NortheastPlace("Rohini Sector 14", "Delhi", "North West Delhi", "Delhi", "110085", 28.7245, 77.1385),
        NortheastPlace("Rohini Sector 18", "Delhi", "North West Delhi", "Delhi", "110089", 28.7415, 77.1315),
        NortheastPlace("Rohini Sector 24", "Delhi", "North West Delhi", "Delhi", "110085", 28.7315, 77.0815),
        NortheastPlace("Pitampura, TV Tower", "Delhi", "North West Delhi", "Delhi", "110034", 28.6985, 77.1415),
        NortheastPlace("Shalimar Bagh", "Delhi", "North West Delhi", "Delhi", "110088", 28.7115, 77.1615),
        NortheastPlace("Prashant Vihar", "Delhi", "North West Delhi", "Delhi", "110085", 28.7115, 77.1315),
        NortheastPlace("Ashok Vihar", "Delhi", "North West Delhi", "Delhi", "110052", 28.6915, 77.1715),
        NortheastPlace("Mangolpuri", "Delhi", "North West Delhi", "Delhi", "110083", 28.6915, 77.0785),
        NortheastPlace("Bawana", "Delhi", "North West Delhi", "Delhi", "110039", 28.7985, 77.0385),

        // East Delhi & North East Delhi
        NortheastPlace("Laxmi Nagar, Vikas Marg", "Delhi", "East Delhi", "Delhi", "110092", 28.6315, 77.2785),
        NortheastPlace("Preet Vihar", "Delhi", "East Delhi", "Delhi", "110092", 28.6415, 77.2915),
        NortheastPlace("Mayur Vihar Phase 1", "Delhi", "East Delhi", "Delhi", "110091", 28.6085, 77.2985),
        NortheastPlace("Mayur Vihar Phase 2", "Delhi", "East Delhi", "Delhi", "110091", 28.6185, 77.3085),
        NortheastPlace("Mayur Vihar Phase 3", "Delhi", "East Delhi", "Delhi", "110096", 28.6015, 77.3315),
        NortheastPlace("Akshardham", "New Delhi", "East Delhi", "Delhi", "110092", 28.6125, 77.2772),
        NortheastPlace("Shakarpur", "Delhi", "East Delhi", "Delhi", "110092", 28.6285, 77.2785),
        NortheastPlace("Patparganj", "Delhi", "East Delhi", "Delhi", "110092", 28.6315, 77.3015),
        NortheastPlace("Anand Vihar ISBT", "Delhi", "East Delhi", "Delhi", "110092", 28.6485, 77.3185),
        NortheastPlace("Shahdara, Metro Station", "Delhi", "Shahdara", "Delhi", "110032", 28.6715, 77.2885),
        NortheastPlace("Dilshad Garden", "Delhi", "Shahdara", "Delhi", "110095", 28.6815, 77.3185),
        NortheastPlace("Seelampur", "Delhi", "North East Delhi", "Delhi", "110053", 28.6685, 77.2685),
        NortheastPlace("Yamuna Vihar", "Delhi", "North East Delhi", "Delhi", "110053", 28.6985, 77.2715),
        NortheastPlace("Bhajanpura", "Delhi", "North East Delhi", "Delhi", "110053", 28.7015, 77.2615),
        NortheastPlace("Karawal Nagar", "Delhi", "North East Delhi", "Delhi", "110094", 28.7285, 77.2785),

        // =========================================================================
        // BIHAR : Major Districts, Towns & Localities
        // =========================================================================
        // Patna District
        NortheastPlace("Gandhi Maidan", "Patna", "Patna", "Bihar", "800001", 25.6207, 85.1456),
        NortheastPlace("Bailey Road, Raja Bazar", "Patna", "Patna", "Bihar", "800014", 25.6095, 85.0885),
        NortheastPlace("Boring Road, Anandpuri", "Patna", "Patna", "Bihar", "800001", 25.6185, 85.1185),
        NortheastPlace("Kankarbagh, Colony More", "Patna", "Patna", "Bihar", "800020", 25.5925, 85.1485),
        NortheastPlace("Patna Sahib, Gurudwara", "Patna", "Patna", "Bihar", "800008", 25.5895, 85.2285),
        NortheastPlace("Danapur Cantt, Khagaul", "Danapur", "Patna", "Bihar", "801503", 25.6325, 85.0455),
        NortheastPlace("Patliputra Colony", "Patna", "Patna", "Bihar", "800013", 25.6315, 85.1085),
        NortheastPlace("Phulwari Sharif, AIIMS Rd", "Patna", "Patna", "Bihar", "801505", 25.5685, 85.0785),
        NortheastPlace("Bihta, IIT Patna", "Bihta", "Patna", "Bihar", "801103", 25.5385, 84.8585),
        NortheastPlace("Fatuha, Triveni", "Fatuha", "Patna", "Bihar", "803201", 25.5085, 85.3185),
        NortheastPlace("Bakhtiyarpur Junction", "Bakhtiyarpur", "Patna", "Bihar", "803212", 25.4585, 85.5285),
        NortheastPlace("Mokama", "Mokama", "Patna", "Bihar", "803302", 25.3985, 85.9185),

        // Gaya & Magadh Division
        NortheastPlace("Bodh Gaya, Mahabodhi Temple", "Bodh Gaya", "Gaya", "Bihar", "824231", 24.6958, 84.9914),
        NortheastPlace("Civil Lines, Tower Chowk", "Gaya", "Gaya", "Bihar", "823001", 24.7955, 85.0085),
        NortheastPlace("Vishnupad Temple, Chand Chaura", "Gaya", "Gaya", "Bihar", "823001", 24.7815, 85.0115),
        NortheastPlace("Sherghati, GT Road", "Sherghati", "Gaya", "Bihar", "824211", 24.5685, 84.7885),
        NortheastPlace("Tekari", "Tekari", "Gaya", "Bihar", "824236", 24.9385, 84.8285),
        NortheastPlace("Jehanabad Court", "Jehanabad", "Jehanabad", "Bihar", "804408", 25.2155, 84.9885),
        NortheastPlace("Makhdumpur", "Makhdumpur", "Jehanabad", "Bihar", "804422", 25.0785, 84.9785),
        NortheastPlace("Arwal", "Arwal", "Arwal", "Bihar", "804401", 25.2485, 84.6785),
        NortheastPlace("Nawada, Main Market", "Nawada", "Nawada", "Bihar", "805110", 24.8885, 85.5385),
        NortheastPlace("Rajauli, NH 31", "Rajauli", "Nawada", "Bihar", "805125", 24.6485, 85.5085),
        NortheastPlace("Aurangabad, Ramesh Chowk", "Aurangabad", "Aurangabad", "Bihar", "824101", 24.7555, 84.3785),
        NortheastPlace("Daudnagar", "Daudnagar", "Aurangabad", "Bihar", "824143", 25.0385, 84.4085),

        // Nalanda Division
        NortheastPlace("Bihar Sharif, Hospital More", "Bihar Sharif", "Nalanda", "Bihar", "803101", 25.1985, 85.5185),
        NortheastPlace("Rajgir, Kund Area", "Rajgir", "Nalanda", "Bihar", "803116", 25.0285, 85.4185),
        NortheastPlace("Nalanda University Ruins", "Nalanda", "Nalanda", "Bihar", "803111", 25.1385, 85.4485),
        NortheastPlace("Hilsa", "Hilsa", "Nalanda", "Bihar", "801302", 25.3185, 85.2785),

        // Tirhut Division : Muzaffarpur, Vaishali, Champaran, Sitamarhi
        NortheastPlace("Mithanpura, Club Road", "Muzaffarpur", "Muzaffarpur", "Bihar", "842002", 26.1185, 85.3985),
        NortheastPlace("Brahampura, Tower Chowk", "Muzaffarpur", "Muzaffarpur", "Bihar", "842003", 26.1385, 85.3685),
        NortheastPlace("Saraiya, Motipur Road", "Saraiya", "Muzaffarpur", "Bihar", "843126", 26.0685, 85.1685),
        NortheastPlace("Hajipur, Ramashish Chowk", "Hajipur", "Vaishali", "Bihar", "844101", 25.6885, 85.2185),
        NortheastPlace("Vaishali, Ashoka Pillar", "Vaishali", "Vaishali", "Bihar", "844128", 25.9985, 85.1285),
        NortheastPlace("Lalganj", "Lalganj", "Vaishali", "Bihar", "844121", 25.8685, 85.1785),
        NortheastPlace("Mahua, Bazar", "Mahua", "Vaishali", "Bihar", "844122", 25.8285, 85.3885),
        NortheastPlace("Motihari, Chhatauni", "Motihari", "East Champaran", "Bihar", "845401", 26.6485, 84.9185),
        NortheastPlace("Raxaul, Nepal Border", "Raxaul", "East Champaran", "Bihar", "845305", 26.9785, 84.7085),
        NortheastPlace("Chakia", "Chakia", "East Champaran", "Bihar", "845412", 26.4185, 85.0485),
        NortheastPlace("Bettiah, Supriya Cinema Rd", "Bettiah", "West Champaran", "Bihar", "845438", 26.8085, 84.5085),
        NortheastPlace("Bagaha, Gandak", "Bagaha", "West Champaran", "Bihar", "845101", 27.0985, 84.0985),
        NortheastPlace("Sitamarhi, Mehsaul Chowk", "Sitamarhi", "Sitamarhi", "Bihar", "843302", 26.5985, 85.4885),
        NortheastPlace("Dumra, Collectorate", "Dumra", "Sitamarhi", "Bihar", "843315", 26.5685, 85.5085),
        NortheastPlace("Sheohar", "Sheohar", "Sheohar", "Bihar", "843329", 26.5185, 85.2985),

        // Saran Division : Chhapra, Siwan, Gopalganj
        NortheastPlace("Chhapra, Municipality Chowk", "Chhapra", "Saran", "Bihar", "841301", 25.7855, 84.7455),
        NortheastPlace("Sonpur, Harihar Nath", "Sonpur", "Saran", "Bihar", "841101", 25.6985, 85.1885),
        NortheastPlace("Siwan, Babunia More", "Siwan", "Siwan", "Bihar", "841226", 26.2285, 84.3585),
        NortheastPlace("Mairwa", "Mairwa", "Siwan", "Bihar", "841239", 26.2385, 84.1585),
        NortheastPlace("Gopalganj, Post Office Chowk", "Gopalganj", "Gopalganj", "Bihar", "841428", 26.4685, 84.4385),
        NortheastPlace("Mirganj", "Mirganj", "Gopalganj", "Bihar", "841438", 26.4285, 84.3385),

        // Darbhanga & Mithila Division
        NortheastPlace("Darbhanga, Tower Chowk", "Darbhanga", "Darbhanga", "Bihar", "846004", 26.1555, 85.8985),
        NortheastPlace("Laheriasarai, Court More", "Darbhanga", "Darbhanga", "Bihar", "846001", 26.1285, 85.9085),
        NortheastPlace("Benipur", "Benipur", "Darbhanga", "Bihar", "847103", 26.1485, 86.1185),
        NortheastPlace("Madhubani, Station Chowk", "Madhubani", "Madhubani", "Bihar", "847211", 26.3585, 86.0785),
        NortheastPlace("Jhanjharpur", "Jhanjharpur", "Madhubani", "Bihar", "847404", 26.2685, 86.2785),
        NortheastPlace("Benipatti", "Benipatti", "Madhubani", "Bihar", "847223", 26.4485, 85.9285),
        NortheastPlace("Samastipur, Magardahi Ghat", "Samastipur", "Samastipur", "Bihar", "848101", 25.8585, 85.7885),
        NortheastPlace("Dalsinghsarai", "Dalsinghsarai", "Samastipur", "Bihar", "848114", 25.6685, 85.8385),
        NortheastPlace("Rosera", "Rosera", "Samastipur", "Bihar", "848210", 25.7485, 86.0185),

        // Kosi & Purnia Division
        NortheastPlace("Saharsa, D.B. Road", "Saharsa", "Saharsa", "Bihar", "852201", 25.8855, 86.5985),
        NortheastPlace("Simri Bakhtiarpur", "Simri Bakhtiarpur", "Saharsa", "Bihar", "852127", 25.7185, 86.5885),
        NortheastPlace("Supaul, Station Road", "Supaul", "Supaul", "Bihar", "852131", 26.1185, 86.6085),
        NortheastPlace("Triveniganj", "Triveniganj", "Supaul", "Bihar", "852139", 26.1085, 86.8485),
        NortheastPlace("Madhepura, College Chowk", "Madhepura", "Madhepura", "Bihar", "852113", 25.9285, 86.7985),
        NortheastPlace("Purnia, Line Bazar", "Purnia", "Purnia", "Bihar", "854301", 25.7815, 87.4785),
        NortheastPlace("Gulabbagh, Mandi", "Purnia", "Purnia", "Bihar", "854326", 25.7785, 87.5285),
        NortheastPlace("Kasba", "Kasba", "Purnia", "Bihar", "854330", 25.8585, 87.5385),
        NortheastPlace("Banmankhi", "Banmankhi", "Purnia", "Bihar", "854202", 25.8985, 87.1685),
        NortheastPlace("Katihar, Mirchaibari", "Katihar", "Katihar", "Bihar", "854105", 25.5485, 87.5785),
        NortheastPlace("Barsoi Junction", "Barsoi", "Katihar", "Bihar", "854317", 25.6885, 87.8985),
        NortheastPlace("Manihari, Ganga Ghat", "Manihari", "Katihar", "Bihar", "854113", 25.3485, 87.6285),
        NortheastPlace("Araria, Zero Mile", "Araria", "Araria", "Bihar", "854311", 26.1485, 87.5185),
        NortheastPlace("Forbesganj, Sadar", "Forbesganj", "Araria", "Bihar", "854318", 26.3085, 87.2585),
        NortheastPlace("Kishanganj, Caltex Chowk", "Kishanganj", "Kishanganj", "Bihar", "855107", 26.0985, 87.9485),
        NortheastPlace("Bahadurganj", "Bahadurganj", "Kishanganj", "Bihar", "855101", 26.2685, 87.8185),

        // Bhagalpur & Munger Division
        NortheastPlace("Bhagalpur, Tilka Manjhi Chowk", "Bhagalpur", "Bhagalpur", "Bihar", "812001", 25.2485, 86.9885),
        NortheastPlace("Zero Mile, Barari", "Bhagalpur", "Bhagalpur", "Bihar", "812003", 25.2585, 87.0385),
        NortheastPlace("Nathnagar", "Bhagalpur", "Bhagalpur", "Bihar", "812006", 25.2285, 86.9385),
        NortheastPlace("Kahalgaon, NTPC", "Kahalgaon", "Bhagalpur", "Bihar", "813203", 25.2685, 87.2385),
        NortheastPlace("Banka, Sadar", "Banka", "Banka", "Bihar", "813102", 24.8885, 86.9185),
        NortheastPlace("Munger, Fort Area", "Munger", "Munger", "Bihar", "811201", 25.3785, 86.4785),
        NortheastPlace("Jamalpur, Railway Workshop", "Jamalpur", "Munger", "Bihar", "811214", 25.3185, 86.4985),
        NortheastPlace("Begusarai, Harhar Mahadev Chowk", "Begusarai", "Begusarai", "Bihar", "851101", 25.4285, 86.1385),
        NortheastPlace("Barauni, Refinary Town", "Barauni", "Begusarai", "Bihar", "851112", 25.4785, 85.9785),
        NortheastPlace("Teghra", "Teghra", "Begusarai", "Bihar", "851133", 25.4785, 85.9185),
        NortheastPlace("Khagaria, Station Chowk", "Khagaria", "Khagaria", "Bihar", "851204", 25.5085, 86.4785),
        NortheastPlace("Gogri Jamalpur", "Khagaria", "Khagaria", "Bihar", "851203", 25.4285, 86.6085),
        NortheastPlace("Lakhisarai, Vidyapeeth Chowk", "Lakhisarai", "Lakhisarai", "Bihar", "811311", 25.1785, 86.0985),
        NortheastPlace("Barahiya", "Barahiya", "Lakhisarai", "Bihar", "811302", 25.2885, 86.0185),
        NortheastPlace("Sheikhpura, Katra Chowk", "Sheikhpura", "Sheikhpura", "Bihar", "811105", 25.1385, 85.8585),
        NortheastPlace("Barbigha", "Barbigha", "Sheikhpura", "Bihar", "811101", 25.2085, 85.7385),
        NortheastPlace("Jamui, Kachahari More", "Jamui", "Jamui", "Bihar", "811307", 24.9185, 86.2285),
        NortheastPlace("Jhajha Junction", "Jhajha", "Jamui", "Bihar", "811308", 24.7785, 86.3785),

        // Shahabad Division : Bhojpur, Buxar, Rohtas, Kaimur
        NortheastPlace("Ara, Gopi Patwa Chowk", "Ara", "Bhojpur", "Bihar", "802301", 25.5585, 84.6685),
        NortheastPlace("Jagdishpur", "Jagdishpur", "Bhojpur", "Bihar", "802158", 25.4785, 84.4185),
        NortheastPlace("Piro", "Piro", "Bhojpur", "Bihar", "802207", 25.3385, 84.4185),
        NortheastPlace("Buxar, Golamber Chowk", "Buxar", "Buxar", "Bihar", "802101", 25.5785, 83.9785),
        NortheastPlace("Dumraon", "Dumraon", "Buxar", "Bihar", "802119", 25.5485, 84.1585),
        NortheastPlace("Sasaram, Post Office More", "Sasaram", "Rohtas", "Bihar", "821115", 24.9485, 84.0285),
        NortheastPlace("Dehri-on-Sone, Thana Chowk", "Dehri", "Rohtas", "Bihar", "821305", 24.9085, 84.1885),
        NortheastPlace("Bikramganj", "Bikramganj", "Rohtas", "Bihar", "802212", 25.2085, 84.2585),
        NortheastPlace("Bhabua, Ekta Chowk", "Bhabua", "Kaimur", "Bihar", "821101", 25.0485, 83.6185),
        NortheastPlace("Mohania, NH 19", "Mohania", "Kaimur", "Bihar", "821109", 25.1785, 83.6285),

        // =========================================================================
        // WEST BENGAL : North Bengal Corridor & Major Districts
        // =========================================================================
        NortheastPlace("Sevoke Road, Siliguri", "Siliguri", "Darjeeling", "West Bengal", "734001", 26.7271, 88.4312),
        NortheastPlace("Bagdogra, Airport More", "Siliguri", "Darjeeling", "West Bengal", "734014", 26.6985, 88.3185),
        NortheastPlace("Matigara, City Centre", "Siliguri", "Darjeeling", "West Bengal", "734010", 26.7185, 88.3885),
        NortheastPlace("Darjeeling, Mall Road", "Darjeeling", "Darjeeling", "West Bengal", "734101", 27.0410, 88.2663),
        NortheastPlace("Kurseong, Hill Cart Rd", "Kurseong", "Darjeeling", "West Bengal", "734203", 26.8815, 88.2785),
        NortheastPlace("Kalimpong, Dambar Chowk", "Kalimpong", "Kalimpong", "West Bengal", "734301", 27.0685, 88.4785),
        NortheastPlace("Jalpaiguri, Kadamtala", "Jalpaiguri", "Jalpaiguri", "West Bengal", "735101", 26.5415, 88.7185),
        NortheastPlace("Malbazar, Dooars", "Malbazar", "Jalpaiguri", "West Bengal", "735221", 26.8615, 88.7485),
        NortheastPlace("Cooch Behar, Rajbari More", "Cooch Behar", "Cooch Behar", "West Bengal", "736101", 26.3215, 89.4485),
        NortheastPlace("Dinhata", "Dinhata", "Cooch Behar", "West Bengal", "736135", 26.1315, 89.4685),
        NortheastPlace("Alipurduar, Chowpathi", "Alipurduar", "Alipurduar", "West Bengal", "736121", 26.4915, 89.5285),
        NortheastPlace("Birpara, Dooars", "Birpara", "Alipurduar", "West Bengal", "735204", 26.7115, 89.1285),
        NortheastPlace("Malda, English Bazar", "Malda", "Malda", "West Bengal", "732101", 25.0085, 88.1485),
        NortheastPlace("Raiganj, Siliguri More", "Raiganj", "Uttar Dinajpur", "West Bengal", "733134", 25.6185, 88.1285),
        NortheastPlace("Islampur, NH 27", "Islampur", "Uttar Dinajpur", "West Bengal", "733202", 26.2685, 88.1985),
        NortheastPlace("Balurghat, Bus Stand", "Balurghat", "Dakshin Dinajpur", "West Bengal", "733101", 25.2285, 88.7685),
        NortheastPlace("Kolkata, Salt Lake Sector 5", "Kolkata", "North 24 Parganas", "West Bengal", "700091", 22.5802, 88.4328),
        NortheastPlace("Howrah Station, Foreshore", "Howrah", "Howrah", "West Bengal", "711101", 22.5855, 88.3415),
        NortheastPlace("New Town, Action Area 1", "Kolkata", "North 24 Parganas", "West Bengal", "700156", 22.5895, 88.4715),
        NortheastPlace("Dum Dum, Airport More", "Kolkata", "North 24 Parganas", "West Bengal", "700052", 22.6515, 88.4415)
    )

    /**
     * Searches embedded regional locations by name, city, district, state, or PIN code for offline map jump.
     */
    fun searchPlaces(query: String, limit: Int = 8): List<NortheastPlace> {
        val q = query.trim().lowercase(Locale.US)
        if (q.length < 2) return emptyList()
        return places.asSequence()
            .filter { p ->
                p.name.lowercase(Locale.US).contains(q) ||
                    p.city.lowercase(Locale.US).contains(q) ||
                    p.district.lowercase(Locale.US).contains(q) ||
                    p.state.lowercase(Locale.US).contains(q) ||
                    p.pincode.contains(q)
            }
            .take(limit)
            .toList()
    }

    /**
     * Resolves GPS coordinates strictly offline using embedded regional geospatial nodes.
     * Guaranteed to work with ZERO internet connectivity across Assam, Arunachal Pradesh,
     * Meghalaya, Manipur, Mizoram, Tripura, Nagaland, Sikkim, and Delhi.
     */
    fun resolveOffline(latitude: Double, longitude: Double): ResolvedAddress? {
        if (latitude == 0.0 && longitude == 0.0) return null

        var nearestPlace: NortheastPlace? = null
        var minDistanceKm = Double.MAX_VALUE

        for (place in places) {
            val dist = haversineKm(latitude, longitude, place.latitude, place.longitude)
            if (dist < minDistanceKm) {
                minDistanceKm = dist
                nearestPlace = place
            }
        }

        if (nearestPlace == null) return null

        // If within 300 km of any regional place, provide rich offline address matching reference styling
        return if (minDistanceKm <= 300.0) {
            val shortCode = OpenLocationCode.getShortCode(latitude, longitude)
            val cityPart = if (nearestPlace.name.contains(nearestPlace.city, ignoreCase = true) || nearestPlace.city.equals(nearestPlace.state, ignoreCase = true)) {
                ""
            } else {
                ", ${nearestPlace.city}"
            }
            val districtPart = if (nearestPlace.district.isNotBlank() &&
                !nearestPlace.name.contains(nearestPlace.district, ignoreCase = true) &&
                !nearestPlace.city.equals(nearestPlace.district, ignoreCase = true) &&
                !nearestPlace.district.equals(nearestPlace.state, ignoreCase = true)
            ) {
                ", ${nearestPlace.district}"
            } else {
                ""
            }

            val formatted = if (minDistanceKm < 0.005) {
                // Within 5 meters of exact landmark node center
                "$shortCode, ${nearestPlace.name}$cityPart$districtPart, ${nearestPlace.state} ${nearestPlace.pincode}, India"
            } else {
                // Dynamically display exact distance and cardinal direction so walking even a few steps visibly changes the address!
                val distMeters = (minDistanceKm * 1000).roundToInt()
                val dir = getCardinalDirection(nearestPlace.latitude, nearestPlace.longitude, latitude, longitude)
                val distStr = if (distMeters < 1000) "${distMeters}m" else String.format(Locale.US, "%.1f km", minDistanceKm)
                "$shortCode, $distStr $dir of ${nearestPlace.name}$cityPart$districtPart, ${nearestPlace.state} ${nearestPlace.pincode}, India"
            }

            ResolvedAddress(
                formattedAddress = formatted,
                city = nearestPlace.city,
                state = nearestPlace.state,
                country = "India",
                isFromCache = true
            )
        } else {
            null
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Earth's radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun getCardinalDirection(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): String {
        val dLon = Math.toRadians(toLon - fromLon)
        val lat1 = Math.toRadians(fromLat)
        val lat2 = Math.toRadians(toLat)

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        var brng = Math.toDegrees(atan2(y, x))
        brng = (brng + 360) % 360

        return when (((brng + 22.5) / 45).toInt() % 8) {
            0 -> "North"
            1 -> "NE"
            2 -> "East"
            3 -> "SE"
            4 -> "South"
            5 -> "SW"
            6 -> "West"
            7 -> "NW"
            else -> "Near"
        }
    }
}
