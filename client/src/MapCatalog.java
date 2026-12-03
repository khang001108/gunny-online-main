/** Stable IDs: original PvP 0-5, dungeons 6-11, selected PC maps 12-38. */
final class MapCatalog {
    static final int COUNT=45, PVP_COUNT=39;
    static final String[] NAMES={"Đu Quay","Rừng Nhiệt Đới","Lớp Học Ma Thuật","Phố Nấm Lùn","Mộc Diệp Trấn","Đáy Biển",
        "Huyệt Ma Kiến • Ải 1","Huyệt Ma Kiến • Nữ Vương","Tà Thần 1","Tà Thần 2 • Bulan","Tà Thần 2 • Bulan","Tà Thần 3 • Sulan",
        "Đường bay ma quái","Olympus","Ba Tư huyền bí","Dạ đàm","Đèn lồng vàng","U tịch trấn","Halloween","Lễ đường","Động Huyền Vũ",
        "Thành hải tặc","Thành Cổ","Maya hoang tàn","Ưu linh quỷ thành","Cầu vận hà","Cầu không gian","Côn Luân tiên cảnh","U tịch trấn (nhỏ)","Cối xay gió",
        "Vườn yêu","Vườn hoa","Vườn linh thú","Chợ Bến Thành","Hồ Hoàn Kiếm","Vũ trụ","Ngưu lang chức nữ","Hang động ngàn năm","Đại hiệp cốc",
        "Boong tàu","Công trường","Xương rồng viễn tây","Bờ biển ngà","Xe lửa","Thần miếu"};
    static String destruction(int map){return map==0||map==39||map>=8&&map<=11?"Không đục":map==3||map==4||map==6||map==7||map>=40?"Đục một phần":"Đục được";}
    static boolean pvp(int map){return map>=0&&(map<6||map>=12&&map<COUNT);}
    static int pvpId(int index){return index<6?index:index+6;}
    static int pvpIndex(int map){return pvp(map)?map<6?map:map-6:-1;}
    static int choice(int map){return pvpIndex(map)+1;}
    static int fromChoice(int choice){return choice==0?-1:pvpId(choice-1);}
}
