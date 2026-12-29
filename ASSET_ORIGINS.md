# Ресурсы Workshop Arms 4.0.0-alpha.1

## 4.0.0-alpha.7.1

Для новой капсулы использованы существующие UV-атласы sun_core и relic_3, ядерный звук и эффекты из alpha.7. Новая геометрия и масштабирование эффектов Workshop Arms.


## 4.0.0-alpha.7

Атрибуция Techguns для наград, цепного оружия, боссов и «Заката» в src/main/resources/TECHGUNS_NOTICE.md. См. также BOSS7.md и SUNFALL.md.


## 4.0.0-alpha.6

Оригинальные атласы laserdeath, bio, flamethrower, largesmoke, splat и два звука смерти Techguns. Подход к рендерингу и кривым адаптирован из DeathEffectEntityRenderer и fxlist.txt: см. TECHGUNS_NOTICE.md.

## 4.0.0-alpha.5.1

К четырём комплектам применены оригинальные панели Techguns, подробнее в TECHGUNS_NOTICE.md.

## 4.0.0-alpha.5

Перечень материалов Techguns, авторство и преобразования находятся в [TECHGUNS_NOTICE.md](src/main/resources/TECHGUNS_NOTICE.md). Оригинальный LICENSE.txt включён как TECHGUNS_LICENSE.txt. Пользователь сообщил о разрешении для личного использования. Публичное распространение не согласовано.

## 4.0.0-alpha.3

Модули models/module/tech, корпуса и детали models/item созданы Codex для Workshop Arms через art/alpha3/modules.cjs. Использованы собственный атлас block/energy, общие узлы и трансформации WA и штатные звуки Minecraft. Пересборка через node art/alpha3/modules.cjs после предыдущих генераторов. Рендер через node art/alpha3/preview.cjs preview.png. Старый экспорт alpha.2 отдельно не запускать, он заменит модели двух винтовок.

Реестр охватывает изменения относительно 3.6.3-WA, commit `4bad474ca0f638389306027e34fdd2c1e1adcd51`. Относительные пути игровых файлов отсчитываются от `src/main/resources/assets/workshoparms/`. Автор новых ресурсов — Codex по заданию владельца Workshop Arms. Внешние модели, эмблемы и текстуры не импортировались. Techguns использован как общее направление детализации. Сторонней атрибуции для новых деталей нет. Лицензия самого проекта этим документом не меняется.

| Файлы | Источник и правовое основание | Версия |
| --- | --- | --- |
| `textures/models/armor/{plate,heavy}_layer_{1,2}.png`, `workshop/AlphaArmor.java` в исходниках Java | Собственные формы и палитры для Workshop Arms в `art/alpha1/{armor,materials,export}.cjs` | alpha.1 |
| `textures/item/{plate,heavy}_{helm,vest,legs,boots}.png` | Оригинальные иконки из геометрии выше, рендер через `tests/Catalog.java` и `render.cjs` | alpha.1 |
| `models/module/frame3_*.json`, `models/module/ak/{stock,rail,barrel,mag,post,handle}*.json`, `textures/block/ak.png` | Новые модели и атлас из `ak.cjs` и `materials.cjs`. Размеры сопряжений взяты из кода Workshop Arms | alpha.1 |
| `models/module/ak/{sight,grip,aux}*.json` | Адаптированы собственные одноимённые модули Workshop Arms из `models/module/` по поручению владельца проекта. Общая текстура `block/reticle` сохранена. Автор исходных файлов в них не указан, действуют условия исходного проекта | 3.6.3-WA → alpha.1 |
| PNG-превью и GLB | Экспорт этих же ресурсов через `preview.cjs` и `editable.cjs`. Служат для ревью, в JAR не входят | alpha.1 |

## Воспроизводимый экспорт

Для обычной сборки достаточно Gradle и Java 21. Готовая геометрия и PNG закоммичены. Для правок графики из корня проекта нужны Node.js, pngjs 7 и для листов превью sharp. Проверено с Node 24, pngjs 7.0.0, sharp 0.35.6.

1. Отредактировать центры, размеры и материалы в `art/alpha1/armor.cjs` либо параметры модулей в `art/alpha1/ak.cjs`. Для брони ось Y направлена вниз. У АК ствол смотрит по +X, центр по Z равен 8. Масштаб 16 единиц на блок.
2. Выполнить `node art/alpha1/export.cjs` и `node art/alpha1/ak.cjs`. Старый `armor_assets.py` пропускает эту пару. Корневой `mesh.bin` относится к прежнему каталогу.
3. Выполнить `gradle testClasses`. Запустить класс `workshop.Catalog` с classpath `sourceSets.test.runtimeClasspath` и записать бинарный stdout в `build/alpha.mesh`. Использовать свежую геометрию после каждого изменения. Для bash можно использовать приведённую ниже задачу через временный init script.
4. Выполнить `node art/alpha1/render.cjs build/alpha.mesh`, затем `gradle check build` и проверку архива по TESTS.md.
5. Для превью и GLB выполнить `node art/alpha1/preview.cjs build/alpha.mesh build` и `node art/alpha1/editable.cjs build/alpha.mesh build`. Статические GLB можно импортировать в Blender. Изменения GLB автоматически в игровой код не переносятся.

Временный файл `catalog.init.gradle` для шага 3. Вызов через `gradle -I catalog.init.gradle exportCatalog`.

```groovy
allprojects {
    afterEvaluate {
        tasks.register('exportCatalog', JavaExec) {
            dependsOn testClasses
            classpath = sourceSets.test.runtimeClasspath
            mainClass = 'workshop.Catalog'
            doFirst { standardOutput = file('build/alpha.mesh').newOutputStream() }
            doLast { standardOutput.close() }
        }
    }
}
```

## 4.0.0-alpha.2

Новые модели и текстуры созданы Codex для Workshop Arms на основе собственных ассетов alpha.1. Общие палитры и экспорт сохранены. Сторонние модели, текстуры, музыка и эмблемы не импортированы. Звуки и частицы вызываются из установленного Minecraft, их файлы не распространяются.

| Игровые файлы | Редактируемые источники |
| --- | --- |
| TechArmor.java, textures/models/armor/{guard,advanced,marine,terminator}_layer_{1,2}.png | art/alpha2/armor.cjs, art/alpha1/materials.cjs, art/alpha1/export.cjs |
| models/item и textures/item для 16 частей | art/alpha2/icons.cjs, tests/Catalog.java |
| models/item/{phoenix,spectrum}.json и textures/block/energy.png | art/alpha2/rifles.cjs, трансформации предмета из модели RPG проекта |
| Контрольный лист и шесть GLB | art/alpha2/preview.cjs и экспорт alpha.1 |

Сначала выполнить `node art/alpha1/export.cjs --tech` и `node art/alpha2/rifles.cjs`. Для генерации сетки в задаче exportCatalog выше добавить `args 'tech'` и заменить имя выходного файла на alpha2.mesh. Затем выполнить `node art/alpha2/icons.cjs build/alpha2.mesh`, `node art/alpha2/preview.cjs build/alpha2.mesh build` и повторить сборку.
