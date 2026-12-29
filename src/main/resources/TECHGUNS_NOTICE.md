# Techguns 2 materials in Workshop Arms 4.0.0-alpha.5

Personal build for the requesting user. The user reports permission for personal reuse from the developers. No permission to redistribute these assets is implied. The original license is included in TECHGUNS_LICENSE.txt. Original assets retain their respective rights and are excluded from the Workshop Arms MIT and legacy audio licenses.

Techguns by pWn3d_1337 and Th3_St4lk3r, as credited in mcmod.info.
Source archive provided by the user, Techguns2-master.zip, https://github.com/pWn3d1337/Techguns2
Original root src/main/resources/assets/techguns/

- textures/fx/laser3.png and laser3_start.png → textures/fx/
- textures/entity/bioblob.png, textures/fx/bio.png and blobs.png → textures/techguns/ with the same relative paths
- sounds/guns/ → sounds/tg/ under assets/workshoparms/. lasergun_shot_a/b/c and laser_pistol_shot_a/b were downmixed to mono for spatial playback. biogun_shot, alienblaster_shot, sonicshotgun_shot, gaussrifle_shot, gauss_rechamber and teslagun_shot use the original a/b/c Ogg files.

Rendering draws on RenderLaserProjectile, RenderBioGunProjectile and RenderTextureProjectile. Implemented for NeoForge 1.21.1 with Workshop Arms pose tracking, server hit messages and bounded client effects. Techguns itself is not required.

## 4.0.0-alpha.5.1 armor adaptation

User-provided archive, same authors and permission. Four texture sheets from textures/models/armor/ are included unchanged in textures/techguns/armor/:
- t2_combat_wood_layer_1.png → guard.
- t3_exo_layer_1.png → advanced.
- powerarmor.png → marine (blue tint preserved).
- powerarmor_mk2_darkgrey.png → terminator.

tech_armor_retexture.py transfers opaque material panels to the existing Workshop Arms 1024×512 UV atlas. WA geometry, armature, lights and armor stats are unchanged. Transferred pixels are resized and blended with the alpha.5 textures. These are adapted textures, not a direct replacement of the source UV layouts.

## 4.0.0-alpha.6 death effects

Source archive Techguns2-master.zip; unchanged originals:
- textures/fx/laserdeath.png, bio.png, flamethrower.png, largesmoke.png, splat.png → textures/techguns/fx/ (bio.png already included in alpha.5).
- sounds/effects/disintegrate.ogg and biodeath.ogg → sounds/tg/death/ (original mono Ogg).

The render approach and alpha/colour pulses are adapted from src/main/java/techguns/client/render/entities/projectiles/DeathEffectEntityRenderer.java; effect selection and sound pairing from client/particle/DeathEffect.java; flame, ash and BIO sprite atlas/time/motion patterns from assets/techguns/particles/fxlist.txt (laserdeathFire, laserdeathAsh and biodeath). Workshop Arms uses its own bounded server payload, Minecraft 1.21.1 VertexConsumer model and emissive translucent RenderType, rather than the old OpenGL fixed-function path. No Techguns dependency. See included original license and personal-use notice above.

## 4.0.0-alpha.6.1
Four newly painted 256x128 UV sheets. Original Techguns armor sheets listed above are used for reference tonal samples. Geometry is unchanged.

## 4.0.0-alpha.7 — Techguns2-master.zip
Component icons: mechanicalpartsobsidiansteel, cyberneticparts, biomass, nuclearpowercell, circuitboardelite, coil, circuitboard. Chain drive: chainsaw_hit_{a,b,c}, chainsaw_swing_{a,b,c}.
Исходники Boss7 и BossVisuals. Скрипт boss_assets.cjs читает переданный архив Techguns2-master.zip. Оригинальные текстуры army_soldier, cyberdemon, supermutant_texture_1, apache, dictator, alienbug использованы для создания материалов шести моделей. 18 записей из sounds/guns и sounds/npcs перечислены в скрипте. Стерео переведено в моно для пространственного воспроизведения. Авторство и условия оригиналов см. TECHGUNS_NOTICE.md и TECHGUNS_LICENSE.txt. Ресурсы размещены в отдельном пространстве имён waboss.
Модели в art/sun_models.py созданы для Workshop Arms. Из архива Techguns2 взяты текстуры guidedmissilelauncher и rocket_nuke, атласы blasterflare01, fireblast, shockwave и largesmoke. Для запуска, взрыва и эха использованы guidedmissilelauncher_shot_a, nukeexplosion и tfg_explosion_echo с преобразованием в моно. Параметры эффекта адаптированы по nuke.txt. Дополнительный мод не требуется.
