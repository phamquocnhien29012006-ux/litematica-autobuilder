# Litematica Auto Builder (Fabric Mod)

Mod Fabric client-side kết hợp với **Litematica** gồm 2 tính năng:
1. **Auto Place (`P`)**: Tự động quét block thiếu quanh người chơi trong schematic, chọn đúng slot hotbar, tính góc xoay (`yaw`/`pitch`) và vị trí mặt chạm (`hitVec` cho Slab trên/dưới, Stairs, Facing...) rồi gửi gói xoay trước khi đặt để ra đúng hướng block ở thế giới thường.
2. **Auto Mine (`M`)**: Tự động chọn công cụ đào nhanh nhất trong hotbar và đào các block nằm trong vùng schematic bị sai loại hoặc nơi schematic yêu cầu để trống (`Air`).

## Cách build
1. Cài JDK 21.
2. Mở terminal trong thư mục project và chỉnh version `minecraft_version`, `yarn_mappings`, `litematica_version`, `malilib_version` trong `gradle.properties` cho khớp với bản Minecraft của bạn.
3. Chạy lệnh:
   ```bash
   ./gradlew build
   ```
4. File `.jar` sẽ nằm trong `build/libs/`. Bỏ vào thư mục `mods/` cùng với `Fabric API`, `MaLiLib` và `Litematica`.
