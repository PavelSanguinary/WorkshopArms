# Карта исходников

## 4.0.0-alpha.7.1

Doom7 — трофей босса, особый тип урона и бюджетные очереди разрушения. Sun7/SunView — выбор капсулы, полёт, пакеты и визуализация. DeathFx — испепеление.


## 4.0.0-alpha.7

Boss7 и BossVisuals — боссы. Sun7 и SunView — пускатель. ChainDrive — цепное оружие. sites.py — структуры. content7.py и merge7.py — рецепты и ресурсы. art/armor7.cjs — броня.

 
## 4.0.0-alpha.6.2

Исправлены поножи всех 16 комплектов: таз и внутренняя подкладка на костях ног. Свободные UV заполнены цветами собственного комплекта. Характеристики и протокол не изменены. Проверки и ограничения описаны в ALPHA62.md.
 
## 4.0.0-alpha.6.1

Четыре технологических комплекта получили новые пиксельные материалы и 16 иконок. Сетка 256×128, 15–17 цветов на комплект. Геометрия, игровой код и протокол alpha.6 сохранены. Генератор и проверки описаны в ALPHA61.md. В игре остаётся проверить движение, тонкие руки и сторонние шейдеры.

## 4.0.0-alpha.6

DeathFx — фильтрация финального DamageSource (лазер/плазма), отложенная публикация после LivingDeathEvent, пакет с UUID, ID, тиком, измерением, позицией и размерами. DeathView — клиентская запись эффекта, материал тела и атласные частицы. DeathTimeline — кривые двух проходов и затухания. pose/DeathRendererMixin — замена основного прохода и ванильного наклона; pose/DeathParticleMixin — подавление ванильного облачка смерти. Fx — два звуковых события. DeathChecks — проверка кривых и пакетного кодека.

## 4.0.0-alpha.5.2

TechMuzzle.between переносит координаты между двумя парами матриц. TechView хранит начальную точку луча, Client.shoot синхронизирует ванильный поворот.
FallProtection задаёт категорию и долю защиты; Health.landing применяет её после ванильных зачарований, Trauma.configure загружает два серверных параметра.

## 4.0.0-alpha.5.1

TechMuzzle задаёт реальные отверстия и преобразует проекции. TechView использует матрицу модели, View вызывает отрисовку локального луча в проходе рук. tech_armor_retexture.py адаптирует четыре атласа.

## 4.0.0-alpha.5

TechView.capture сохраняет положение дула из Client.modules. TechView рисует лучи, волны, следы и дуги. PlasmaView отвечает за полёт и брызги. Fx и sounds.json регистрируют восемь наборов tg_. TechBalanceChecks проверяет интервалы и зональные расчёты.

## 4.0.0-alpha.4

TechAmmo, EnergyRifle, Order и View отвечают за совместимость, расход, возврат и HUD. ReloadAudio ставит серверные звуки в очередь. ShotFx передаёт траектории в TechView. Arsenal резервирует профили 7 и 8 для лазеров с модулем. Tech, MedicalGear и Health разделяют общий атрибут брони и зональную защиту. Модели боеприпасов генерирует tech_ammo_assets.py.

## 4.0.0-alpha.3

Arsenal.java задаёт отдельный диапазон кодов с 7 × Kit.COUNT, по 288 сборок на корпус. Старые винтовки без нового кода читаются как штатные. Kit, Studio и Order используют один перечень деталей. EnergyRifle расширяет Gun. Client регистрирует динамические слои, Motion и View отвечают за позу и прицел. Генератор модулей — art/alpha3/modules.cjs.

Входная точка: `src/main/java/workshop/`. Ниже — адреса для первичного поиска; точные вызовы уточнять по исходникам.

| Задача | Сначала читать |
| --- | --- |
| Технологическая броня и винтовки | `Tech.java`, `TechArmor.java`, `EnergyRifle.java`, `MedicalGear.java`, `Health.java`, `Order.java`, `art/alpha2/`, `TECH_ALPHA2.md` |
| Эталоны 4.0.0-alpha.1 | `ArmorShapes.java` → `AlphaArmor.java`, `Client.layers/modules` → `AkModels.java`, `art/alpha1/`, `ASSET_ORIGINS.md`, `tests/AlphaChecks.java` |
| Регистрация предметов/блоков/вкладок | `Workshop.java`, `MedicalGear.java`, `Factory.java` |
| Характеристики сборки огнестрела | `Kit.java`, `Gun.java`, `Feed.java` |
| Выстрелы и попадания | `Gun.java`, `Combat.java`, `Body.java`, `Health.java` |
| Ближний бой/прочность | `Combat.java`, `Blade.java`, `Style.java`, `MeleeSweep.java`, `Wear.java` |
| Зоны тела/отладка | `Body.java`, `Health.java`, `HitDebug.java`, `HitView.java` |
| Раны/кровотечение/переломы | `Health.java`, `Trauma.java`, `Prognosis.java` |
| Перезарядка, модель и HUD | `Feed.java`, `Gun.java`, `Health.java`, `Signal.java`, `Motion.java`, `View.java` |
| Медицинское меню и сетевые данные | `HealthScreen.java`, `HealthNet.java`, `VisualCare.java` |
| Медикаменты | `MedicalGear.java`, `Supply.java`, `Trauma.java`, `Health.java` |
| Броня/бонусы/3D | `MedicalGear.java`, `Sets.java`, `ArmorShapes.java` |
| Дополнительная экипировка | `Gear.java`, `GearClient.java`, `EquipmentView.java`, `Harness.java` |
| Станки и производство | `Factory.java`, `FactoryScreen.java`, `WorkQueue.java`, `Supply.java` |
| Ресурсы и генерация | `armor_assets.py`, `medical_assets.py`, `production_assets.py`, `base_recipes.json` |
| Частицы/трассеры/звук | `ShotFx.java`, `ShotView.java`, `Fx.java`, `Muzzle.java`, `src/main/resources` |
| Сеть/управление | `Order.java`, `Signal.java`, `Client.java` |
| Конфигурации | `Sets.java`, `Health.java`, `VisualCare.java` |
| Проверка содержимого JAR | `check.py` |
| Java-тесты | `tests/*.java` |

При разработке сначала читать одну строку карты, затем по вызовам перейти к зависимостям; после крупных рефакторингов обновлять таблицу.
