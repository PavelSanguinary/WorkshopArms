# Карта исходников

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
