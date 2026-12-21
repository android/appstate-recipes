# StateStore Persistence Recipe (`statestore-datastore` and `StateStoreCustomPersistence`)

This recipe demonstrates two ways to persist keys in a `StateStore` across process death:
- **Built-in `statestore-datastore` (`PersistToDataStore` and `StateStore.syncToDataStore`)**: Out-of-the-box persistence backed by Jetpack `DataStore` and `kotlinx.serialization` JSON.
- **Custom persistence via `listener` (`StateStoreCustomPersistence` and `StateStore.syncToCustomPersistence`)**: For cases where you want to sync `StateStore` to your own key-value backend (such as `SharedPreferences`, SQLite, encrypted storage, or a multiplatform settings store) without being tied to `DataStore` or `kotlinx.serialization` JSON.

---

## 1. Out-of-the-Box Persistence with `statestore-datastore`

When `DataStore` and `kotlinx.serialization` JSON fit your app, `statestore-datastore` handles serialization, restoration, and saving automatically:

1. Implement `PersistToDataStore<T>` on persisted `StateStoreKey`s with a stable `name` and `KSerializer<T>` (annotating any custom value types with `@Serializable`).
2. Prime persisted keys at startup so they appear in `StateStore.keys` immediately.
3. Call `stateStore.syncToDataStore(filePath, dataStoreScope)`.

```kotlin
@Serializable
enum class ReadingFontScale(val label: String) {
    SMALL("Small"),
    DEFAULT("Default"),
    LARGE("Large"),
}

object DarkThemeKey : StateStoreKey<Boolean>(defaultValue = false), PersistToDataStore<Boolean> {
    override val name = "dark_theme"
    override val serializer = Boolean.serializer()
}

object FontScaleKey :
    StateStoreKey<ReadingFontScale>(defaultValue = ReadingFontScale.DEFAULT),
    PersistToDataStore<ReadingFontScale> {
    override val name = "font_scale"
    override val serializer = ReadingFontScale.serializer()
}

suspend fun StateStore.syncReaderSettings(
    filePath: String,
    dataStoreScope: CoroutineScope,
) {
    getState(DarkThemeKey)
    getState(FontScaleKey)
    syncToDataStore(filePath, dataStoreScope)
}
```

---

## 2. Custom Persistence via `listener` (Bring Your Own Key-Value Backend)

If you want to sync `StateStore` to your own key-value backend without being tied to `DataStore` or `kotlinx.serialization` JSON, you can write your own sync extension on top of AppState's public primitives: `listener`, `StateStore.keys`, `StateStore.getState`, and `StateStore.setState`.

### Defining `StateStoreCustomPersistence`

```kotlin
sealed interface CustomPersistenceLookup<out T> {
    data object Absent : CustomPersistenceLookup<Nothing>
    data class Found<T>(val value: T) : CustomPersistenceLookup<T>
}

interface StateStoreCustomPersistence {
    fun shouldPersist(key: StateStoreKey<*>): Boolean
    suspend fun <T> restore(key: StateStoreKey<T>): CustomPersistenceLookup<T>
    suspend fun <T> save(key: StateStoreKey<T>, value: T)
}

private object Uninitialized

suspend fun StateStore.syncToCustomPersistence(
    customPersistence: StateStoreCustomPersistence,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    listener(dispatcher = dispatcher) {
        for (stateKey in keys.filter { customPersistence.shouldPersist(it) }) {
            key(stateKey) {
                SyncCustomKeyEffect(
                    stateKey = stateKey,
                    customPersistence = customPersistence,
                )
            }
        }
    }
}

@Composable
private fun <T> StateStore.SyncCustomKeyEffect(
    stateKey: StateStoreKey<T>,
    customPersistence: StateStoreCustomPersistence,
) {
    var isRestored by remember { mutableStateOf(false) }
    val lastPersisted = remember { mutableStateOf<Any?>(Uninitialized) }
    val currentValue = getState(stateKey).value

    LaunchedEffect(stateKey) {
        when (val lookup = customPersistence.restore(stateKey)) {
            is CustomPersistenceLookup.Found -> {
                lastPersisted.value = lookup.value
                setState(stateKey, lookup.value)
            }
            CustomPersistenceLookup.Absent -> {
                lastPersisted.value = stateKey.defaultValue
            }
        }
        isRestored = true
    }

    if (isRestored) {
        LaunchedEffect(stateKey, currentValue) {
            if (currentValue != lastPersisted.value) {
                customPersistence.save(stateKey, currentValue)
                lastPersisted.value = currentValue
            }
        }
    }
}
```

### Backing Keys with `SharedPreferences` (No `@Serializable` or JSON)

```kotlin
interface CustomPersistenceKey {
    val storageKey: String
}

object CompactLayoutKey :
    StateStoreKey<Boolean>(defaultValue = false),
    CustomPersistenceKey {
    override val storageKey: String = "compact_layout"
}

object SavedCounterKey :
    StateStoreKey<Int>(defaultValue = 0),
    CustomPersistenceKey {
    override val storageKey: String = "saved_counter"
}

// Prime persisted keys in StateStore, then launch the custom sync loop:
stateStore.getState(CompactLayoutKey)
stateStore.getState(SavedCounterKey)
scope.launch {
    stateStore.syncToCustomPersistence(SharedPreferencesCustomPersistence(sharedPrefs))
}
```

---

## How `syncToCustomPersistence` Works

1. **Reactive Key Discovery (`StateStore.keys` + `listener`)**:
   - `StateStore.keys` is backed by a Compose snapshot map, so reading `keys` inside `listener` automatically recomposes whenever a key is registered.
   - Because a key enters `StateStore.keys` on first `getState` or `setState`, prime persisted keys with `getState(...)` at startup so they are restored before UI reads them.
2. **Per-Key Composition Identity (`key(stateKey)`)**:
   - Filtering persisted keys before `key(stateKey) { ... }` anchors `remember` and `LaunchedEffect` to the `StateStoreKey` instance rather than loop index, keeping sibling keys unaffected when persistence filtering changes or unpersisted keys are registered.
3. **Restore Before Save & Echo Suppression**:
   - The save effect is composed only once `isRestored == true` so initial default values never overwrite stored values while `restore` is still in flight.
   - Tracking `lastPersisted` prevents a newly restored value from immediately bouncing back to `save` as a redundant write, while `CustomPersistenceLookup.Absent` vs `CustomPersistenceLookup.Found` lets nullable keys distinguish "never stored" from an explicit `null`.
