# Argon Output: android-codebase-index (scoped)
- Timestamp: 2026-10-20_1739
- Chat URL: `https://gemini.google.com/app/d843448f03e68cb8`
- Prompt Source: `.argon/prompts/2026-10-20_1739_android-codebase-index.prompt.md`

Below is a comprehensive, production-grade INDEX.md architectural blueprint. It is structured specifically to give both human engineers and AI coding assistants deterministic context, explicit file boundaries, and strict implementation contracts so modifications happen with zero guesswork.

INDEX.md — Android Codebase Architecture & AI Navigation Index

Purpose: This file is the authoritative architectural map and modification contract for this repository. Developers and AI coding assistants must consult this index before creating, moving, or modifying files to preserve architectural boundaries, unidirectional data flow, and database integrity.

Tech Stack & Environment Baseline
Category	Technology / Library	Contract & Usage Standard
Language	Kotlin (2.0+)	Coroutines, Flows, sealed interfaces, value classes, explicit immutability
UI Framework	Jetpack Compose (Material 3)	100% declarative UI, single-activity architecture, zero XML layouts or Fragments
Architecture	MVVM + Clean UDF	Unidirectional Data Flow (State down, Events up), reactive StateFlow pipelines
Navigation	Navigation Compose (2.8+)	Type-safe Kotlin Serialization routes (@Serializable), centralized AppNavHost
Persistence	Room Database (2.6+)	Offline-first Single Source of Truth (SSOT), reactive Flow queries, strict schema exports
Dependency Injection	Hilt (Dagger) / Koin	Constructor injection across ViewModels, Repositories, and UseCases
Async & Streams	Kotlin Coroutines & Flow	Structured concurrency via viewModelScope, injected CoroutineDispatcher instances
Build System	Gradle (Kotlin DSL)	Centralized dependency management via gradle/libs.versions.toml
1. Architecture & Layering Overview

The application enforces a strict three-layer architecture (Presentation, Domain, Data) governed by Unidirectional Data Flow (UDF) and a Single-Activity Jetpack Compose lifecycle. Dependencies point strictly inward: Presentation → Domain ← Data.

Plaintext
+-----------------------------------------------------------------------------------+
|                            SINGLE ACTIVITY (MainActivity)                         |
|   AppTheme -> Root Scaffold / WindowInsets -> AppNavHost (Type-Safe Navigation)   |
+-----------------------------------------------------------------------------------+
                                         |
                                         v
+-----------------------------------------------------------------------------------+
|                               PRESENTATION LAYER                                  |
|                                                                                   |
|  +-----------------------------+              +--------------------------------+  |
|  |   Compose UI (*Screen.kt)   |  UiEvent(s)  |    ViewModel (*ViewModel.kt)   |  |
|  |  - Stateless & Previewable  | -----------> |  - Holds MutableStateFlow      |  |
|  |  - Observes State lifecycle |              |  - Exposes immutable UiState   |  |
|  |  - Renders ActiveModal enum | <----------- |  - Emits one-off UiEffect      |  |
|  +-----------------------------+   UiState    +--------------------------------+  |
+-----------------------------------------------------------------------------------+
                                         |                        ^
                            Calls suspend / Flow                  | Emits Domain Models
                                         v                        |
+-----------------------------------------------------------------------------------+
|                                  DOMAIN LAYER                                     |
|  - Pure Kotlin (Zero Android / Compose / Room imports allowed)                    |
|  - Domain Models (*Model.kt): Clean, immutable business entities                  |
|  - UseCases (*UseCase.kt): Complex multi-repository business orchestration        |
|  - Repository Interfaces (*Repository.kt): Contracts implemented by Data Layer    |
+-----------------------------------------------------------------------------------+
                                         |                        ^
                            Implements Interfaces                 | Maps Entity -> Domain
                                         v                        |
+-----------------------------------------------------------------------------------+
|                                   DATA LAYER                                      |
|  - Repository Implementations (*RepositoryImpl.kt): Mediates local/remote data    |
|  - Mappers (*Mapper.kt): Bidirectional conversion between Entity and Domain       |
|  - Room Database (AppDatabase.kt) -> DAOs (*Dao.kt) -> Entities (*Entity.kt)      |
|  - DataStore / Preferences: Lightweight key-value user settings                   |
+-----------------------------------------------------------------------------------+
Layer Rules & Boundary Contracts

Presentation Layer (ui/, feature/)

Single-Activity Entry: MainActivity is the sole Android ComponentActivity. It initializes edge-to-edge display (enableEdgeToEdge()), sets the Compose content root, wraps the tree in AppTheme, and hosts AppNavHost.

UI Components: Divided into a Stateful Route (*Route) that injects the ViewModel and collects lifecycle-aware state via collectAsStateWithLifecycle(), and a Stateless Screen (*Screen) that accepts plain UiState and an (UiEvent) → Unit lambda.

ViewModels: Manage screen-level state and orchestrate business calls. ViewModels never reference Context, Resources, Activity, or Compose UI types (Color, ImageVector, TextFieldValue).

Domain Layer (domain/)

Pure Kotlin Enforcement: Must compile without Android framework dependencies (except @Immutable annotations if shared with Compose stability configuration).

Models: Represent the canonical shapes the app operates on. Decoupled from SQLite column constraints (@Entity) and network serialization tags.

UseCases (Optional/Selective): Created only when business logic combines multiple repositories or contains complex reusable rules. Simple CRUD pass-throughs call the Repository directly from the ViewModel.

Data Layer (data/)

Single Source of Truth (SSOT): The UI never mutates displayed lists directly in memory after a write action. Instead, UI actions invoke a repository write method → Room updates the underlying SQLite table → Room automatically emits the updated dataset down the active Flow → ViewModel maps it to UiState.

Encapsulation: Room @Entity classes, @Dao interfaces, and database transactions are internal to the Data layer and never exposed to ViewModels or Composable screens.

2. Codebase Map & Directory Layout

All source code resides under app/src/main/java/com/app/project/ (adjust root package name as configured in build.gradle.kts).

Directory Tree
Plaintext
project-root/
├── gradle/
│   └── libs.versions.toml                  # Centralized versions, libraries, and plugins catalog
├── app/
│   ├── schemas/                            # Auto-exported Room JSON schemas (committed to Git)
│   ├── build.gradle.kts                    # App module build config, Room KSP args, Compose options
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml         # Single-Activity declaration, permissions, app backup rules
│       │   └── java/com/app/project/
│       │       ├── App.kt                  # Application class (@HiltAndroidApp / DI initialization)
│       │       ├── MainActivity.kt         # Single-Activity host, edge-to-edge setup, AppNavHost root
│       │       │
│       │       ├── core/                   # Cross-cutting infrastructure & design system
│       │       │   ├── common/             # Dispatchers, Result wrappers, Date/Time formatters
│       │       │   ├── designsystem/       # Theme.kt, Color.kt, Type.kt, Shape.kt, Icons.kt
│       │       │   └── ui/                 # Shared stateless UI components (AppButton, EmptyState, etc.)
│       │       │
│       │       ├── di/                     # Dependency Injection modules
│       │       │   ├── DatabaseModule.kt   # Provides Room AppDatabase & singleton DAOs
│       │       │   ├── RepositoryModule.kt # Binds *RepositoryImpl to *Repository interfaces
│       │       │   └── CoroutineModule.kt  # Provides @IoDispatcher, @DefaultDispatcher, @MainDispatcher
│       │       │
│       │       ├── navigation/             # Centralized Single-Activity Navigation
│       │       │   ├── AppNavHost.kt       # Root NavHost mapping @Serializable routes to *Route composables
│       │       │   ├── ScreenRoutes.kt     # @Serializable route definitions & deep-link contracts
│       │       │   └── TopLevelDestination.kt # Bottom bar / Navigation rail destination metadata
│       │       │
│       │       ├── domain/                 # Pure Business Logic & Contracts
│       │       │   ├── model/              # Immutable domain models (e.g., TaskItem.kt, UserProfile.kt)
│       │       │   ├── repository/         # Repository interfaces (e.g., TaskRepository.kt)
│       │       │   └── usecase/            # Complex business rules (e.g., GetFilteredTasksUseCase.kt)
│       │       │
│       │       ├── data/                   # Data Persistence, Room & Repository Implementations
│       │       │   ├── local/
│       │       │   │   ├── AppDatabase.kt  # @Database definition, version, entities list, migrations
│       │       │   │   ├── converter/      # Room @TypeConverter classes (Instant, UUID, Enums, Lists)
│       │       │   │   ├── dao/            # @Dao interfaces (e.g., TaskDao.kt)
│       │       │   │   ├── entity/         # @Entity table definitions (e.g., TaskEntity.kt)
│       │       │   │   └── migration/      # Manual Migration(x, y) & AutoMigrationSpec definitions
│       │       │   ├── datastore/          # Jetpack DataStore for user preferences & onboarding flags
│       │       │   ├── mapper/             # Extension functions: Entity <-> Domain conversions
│       │       │   └── repository/         # Concrete implementations (e.g., TaskRepositoryImpl.kt)
│       │       │
│       │       └── feature/                # Feature slices (Presentation Layer)
│       │           └── [feature_name]/     # e.g., dashboard/, editor/, settings/
│       │               ├── *Screen.kt      # Contains *Route (stateful) and *Screen (stateless)
│       │               ├── *ViewModel.kt   # Screen ViewModel managing state & business calls
│       │               ├── *Contract.kt    # UiState, UiEvent (user intents), UiEffect (one-off events)
│       │               └── components/     # Feature-private Compose components, modals, bottom sheets
│       │
│       ├── test/                           # JVM Unit Tests (ViewModels, UseCases, Mappers, Repositories)
│       └── androidTest/                    # Instrumented Tests (Room DAO/Migration tests, Compose UI tests)
File-by-File Purpose & Modification Guide
File Pattern	Layer	Primary Responsibility	Allowed Dependencies	Strictly Forbidden
MainActivity.kt	Presentation (Root)	Initializes theme, window insets, and mounts AppNavHost	core/designsystem, navigation	Business logic, direct DAO/Repository calls, screen state
*Contract.kt	Presentation	Defines @Immutable data class *UiState, sealed interface *UiEvent, sealed interface *UiEffect	domain/model, Kotlin stdlib	Android Context, Room @Entity, mutable collections (ArrayList)
*ViewModel.kt	Presentation	Transforms repository Flow streams into StateFlow of UiState; processes UiEvent	domain/repository, domain/usecase, SavedStateHandle	androidx.compose.ui.*, android.content.Context, android.view.*, Room DAOs
*Screen.kt	Presentation	Renders declarative UI from UiState; dispatches user interactions via (UiEvent) → Unit	core/designsystem, core/ui, domain/model, *Contract.kt	Direct repository/DAO calls, business calculations, mutating state outside VM
feature/*/components/*	Presentation	Reusable sub-components, dialogs, and bottom sheets scoped to a single feature	core/designsystem, domain/model	Injecting ViewModel directly inside child components (always hoist state)
domain/model/*.kt	Domain	Clean data structures representing business concepts	Kotlin stdlib, kotlinx.datetime	Room annotations (@Entity, @ColumnInfo), Retrofit/Gson tags
domain/repository/*.kt	Domain	Interfaces defining data operations (Flow for reads, suspend for writes)	domain/model, kotlinx.coroutines.flow.Flow	Room Dao types, database entities, Android framework classes
data/local/entity/*Entity.kt	Data	SQLite table schemas, primary keys, foreign keys, and column indices	androidx.room.*, Kotlin primitives/types	Domain logic, UI formatting helpers
data/local/dao/*Dao.kt	Data	SQL queries, reactive Flow observers, @Upsert / @Transaction operations	androidx.room.*, data/local/entity/*	Exposing domain models directly (unless via dedicated DB view/tuple)
data/mapper/*Mapper.kt	Data	Pure extension functions (Entity.toDomain(), Domain.toEntity())	data/local/entity, domain/model	Side effects, I/O operations, threading logic
data/repository/*Impl.kt	Data	Implements domain repository interfaces, coordinates DAOs, applies mappers and dispatchers	domain/repository, data/local/dao, data/mapper	UI state management, navigation logic
3. State & Navigation Flow
Unidirectional State Contract (*Contract.kt)

Every screen feature defines a deterministic contract in [Feature]Contract.kt consisting of three elements:

UiState: A single @Immutable data class representing everything visible on screen at any given frame (loading flags, domain data lists, active modal/sheet state, input field values).

UiEvent: A sealed interface representing every user action or lifecycle trigger sent from the UI to the ViewModel.

UiEffect: A sealed interface for one-time side effects consumed once by the Route composable (e.g., showing a Snackbar, triggering haptic feedback, or requesting navigation).

Kotlin
// feature/tasks/TasksContract.kt
package com.app.project.feature.tasks

import androidx.compose.runtime.Immutable
import com.app.project.domain.model.TaskItem
import com.app.project.domain.model.TaskFilter

@Immutable
data class TasksUiState(
    val isLoading: Boolean = true,
    val tasks: List<TaskItem> = emptyList(),
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val activeModal: TasksModalState = TasksModalState.None,
    val errorMessage: String? = null
)

/**
 * State-driven modal & bottom sheet orchestration.
 * Eliminates multiple conflicting boolean flags (e.g., showEditSheet, showDeleteDialog).
 */
@Immutable
sealed interface TasksModalState {
    data object None : TasksModalState
    data class FilterBottomSheet(val currentFilter: TaskFilter) : TasksModalState
    data class EditTaskBottomSheet(val task: TaskItem?) : TasksModalState // null = create new
    data class DeleteConfirmationDialog(val taskId: String, val taskTitle: String) : TasksModalState
}

sealed interface TasksUiEvent {
    data class OnSearchQueryChanged(val query: String) : TasksUiEvent
    data class OnFilterSelected(val filter: TaskFilter) : TasksUiEvent
    data class OnTaskCheckedChanged(val taskId: String, val isCompleted: Boolean) : TasksUiEvent
    data class OnOpenEditSheet(val task: TaskItem? = null) : TasksUiEvent
    data class OnSaveTask(val title: String, val notes: String) : TasksUiEvent
    data class OnRequestDeleteTask(val task: TaskItem) : TasksUiEvent
    data class OnConfirmDeleteTask(val taskId: String) : TasksUiEvent
    data object OnDismissModal : TasksUiEvent
}

sealed interface TasksUiEffect {
    data class ShowSnackbar(val message: String) : TasksUiEffect
    data class NavigateToTaskDetail(val taskId: String) : TasksUiEffect
}
ViewModel State Pipeline Pattern (*ViewModel.kt)

ViewModels combine reactive database Flow streams with local UI state (such as search queries, filters, and modal states) using combine and stateIn with SharingStarted.WhileSubscribed(5_000).

Kotlin
// feature/tasks/TasksViewModel.kt
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val _activeModal = MutableStateFlow<TasksModalState>(TasksModalState.None)

    private val _effects = Channel<TasksUiEffect>(Channel.BUFFERED)
    val effects: Flow<TasksUiEffect> = _effects.receiveAsFlow()

    val uiState: StateFlow<TasksUiState> = combine(
        _searchQuery,
        _selectedFilter,
        _activeModal,
        taskRepository.observeTasks()
    ) { query, filter, modal, allTasks ->
        val filtered = allTasks.filter { task ->
            task.matchesFilter(filter) && task.matchesQuery(query)
        }
        TasksUiState(
            isLoading = false,
            tasks = filtered,
            selectedFilter = filter,
            searchQuery = query,
            activeModal = modal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState()
    )

    fun onEvent(event: TasksUiEvent) {
        when (event) {
            is TasksUiEvent.OnSearchQueryChanged -> _searchQuery.value = event.query
            is TasksUiEvent.OnFilterSelected -> {
                _selectedFilter.value = event.filter
                _activeModal.value = TasksModalState.None
            }
            is TasksUiEvent.OnOpenEditSheet -> {
                _activeModal.value = TasksModalState.EditTaskBottomSheet(event.task)
            }
            is TasksUiEvent.OnDismissModal -> {
                _activeModal.value = TasksModalState.None
            }
            is TasksUiEvent.OnConfirmDeleteTask -> {
                viewModelScope.launch {
                    taskRepository.deleteTaskById(event.taskId)
                    _activeModal.value = TasksModalState.None
                    _effects.send(TasksUiEffect.ShowSnackbar("Task deleted"))
                }
            }
            // ... handle remaining events
            else -> Unit
        }
    }
}
Route vs. Screen Splitting & Modal / Bottom Sheet Orchestration

Never use multiple independent booleans (var showSheet1, var showDialog2) in UiState. Always model dialogs and bottom sheets as a mutually exclusive sealed interface (e.g., TasksModalState) inside UiState.

Bottom Sheet Lifecycle Contract: When rendering a ModalBottomSheet, synchronize its animation state (rememberModalBottomSheetState) with TasksUiEvent.OnDismissModal so both swipe-to-dismiss and button-driven dismissal cleanly animate before removing the sheet from composition.

Kotlin
// feature/tasks/TasksScreen.kt
@Composable
fun TasksRoute(
    onNavigateToDetail: (String) -> Unit,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effects) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TasksUiEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
                is TasksUiEffect.NavigateToTaskDetail -> onNavigateToDetail(effect.taskId)
            }
        }
    }

    TasksScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onEvent = viewModel::onEvent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    uiState: TasksUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (TasksUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    val dismissSheetWithAnimation: () -> Unit = {
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onEvent(TasksUiEvent.OnDismissModal)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        // Main Screen Content
        TasksContentList(
            tasks = uiState.tasks,
            onEvent = onEvent,
            modifier = Modifier.padding(innerPadding)
        )

        // Centralized Modal & Bottom Sheet Host
        when (val modal = uiState.activeModal) {
            is TasksModalState.None -> Unit
            is TasksModalState.FilterBottomSheet -> {
                ModalBottomSheet(
                    onDismissRequest = { onEvent(TasksUiEvent.OnDismissModal) },
                    sheetState = sheetState
                ) {
                    FilterSheetContent(
                        selectedFilter = modal.currentFilter,
                        onSelectFilter = { filter ->
                            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                                onEvent(TasksUiEvent.OnFilterSelected(filter))
                            }
                        }
                    )
                }
            }
            is TasksModalState.EditTaskBottomSheet -> {
                ModalBottomSheet(
                    onDismissRequest = { onEvent(TasksUiEvent.OnDismissModal) },
                    sheetState = sheetState
                ) {
                    EditTaskSheetContent(
                        initialTask = modal.task,
                        onSave = { title, notes ->
                            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                                onEvent(TasksUiEvent.OnSaveTask(title, notes))
                            }
                        },
                        onCancel = dismissSheetWithAnimation
                    )
                }
            }
            is TasksModalState.DeleteConfirmationDialog -> {
                AlertDialog(
                    onDismissRequest = { onEvent(TasksUiEvent.OnDismissModal) },
                    title = { Text("Delete Task?") },
                    text = { Text("Are you sure you want to delete \"${modal.taskTitle}\"?") },
                    confirmButton = {
                        TextButton(onClick = { onEvent(TasksUiEvent.OnConfirmDeleteTask(modal.taskId)) }) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { onEvent(TasksUiEvent.OnDismissModal) }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}
Type-Safe Single-Activity Navigation (navigation/)

All routes are defined in navigation/ScreenRoutes.kt using @Serializable objects and data classes. String-concatenated routes ("detail/{id}") are strictly prohibited.

Kotlin
// navigation/ScreenRoutes.kt
package com.app.project.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object TasksDashboard : AppRoute

    @Serializable
    data class TaskDetail(val taskId: String) : AppRoute

    @Serializable
    data object Settings : AppRoute
}


Passing Arguments: Pass only lightweight identifiers (taskId: String, itemId: Long) in navigation routes. Never pass complex serialized domain objects through navigation arguments; instead, extract the ID inside the destination ViewModel via savedStateHandle.toRoute<AppRoute.TaskDetail>().taskId and observe the fresh record from Repository / Room.

Navigation Execution: Composable screens never hold a reference to NavController. They invoke semantic lambdas (e.g., onNavigateToDetail: (String) → Unit) passed down from AppNavHost.kt.

4. Data Persistence & Schema Contracts
Room Schema & Entity Rules (data/local/entity/)

Table & Column Naming:

Always declare explicit tableName in @Entity(tableName = "...") using snake_case plural nouns (e.g., "tasks", "user_profiles").

Always declare explicit @ColumnInfo(name = "...") in snake_case so Kotlin property refactors never break SQLite schemas.

Indexing & Foreign Keys:

Any column used in WHERE, JOIN, or ORDER BY clauses or acting as a Foreign Key must have an explicit @Index defined in the @Entity header.

Kotlin
// data/local/entity/TaskEntity.kt
package com.app.project.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["is_completed"]),
        Index(value = ["created_at_epoch_ms"])
    ]
)
data class TaskEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "notes", defaultValue = "")
    val notes: String,

    @ColumnInfo(name = "is_completed", defaultValue = "0")
    val isCompleted: Boolean,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAt: Instant,

    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAt: Instant
)
DAO Contracts (data/local/dao/)

Reactive Reads: Return Flow<List<*Entity>> or Flow<*Entity?>. Room automatically dispatches these queries on its background query executor.

One-Shot Writes: Mark all write/mutation functions (@Upsert, @Insert, @Update, @Delete, custom @Query mutations) with suspend.

Relational Reads: Any query returning a @Relation data class (1-to-many or many-to-many) must be annotated with @Transaction to guarantee atomic reads across tables.

Kotlin
// data/local/dao/TaskDao.kt
package com.app.project.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.app.project.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY is_completed ASC, created_at_epoch_ms DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskById(taskId: String): Flow<TaskEntity?>

    @Upsert
    suspend fun upsertTask(entity: TaskEntity)

    @Query("UPDATE tasks SET is_completed = :isCompleted, updated_at_epoch_ms = :updatedAt WHERE id = :taskId")
    suspend fun updateCompletionStatus(taskId: String, isCompleted: Boolean, updatedAt: Long)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)
}
Database Configuration & Schema Migration Protocol

Schema Export Mandatory: exportSchema = true is strictly enforced on AppDatabase. KSP is configured in app/build.gradle.kts to export JSON schema snapshots into $projectDir/schemas. Every schema JSON file must be tracked in version control.

Never Use Destructive Migrations in Production: fallbackToDestructiveMigration() is forbidden in release builds.

Migration Decision Tree:

Adding a table or adding a column with defaultValue: Increment version in AppDatabase.kt and add an @AutoMigration(from = X, to = Y) entry.

Renaming/Deleting columns or tables: Increment version, add @AutoMigration(from = X, to = Y, spec = DatabaseMigrations.SchemaXtoY::class), and annotate the spec class with @RenameColumn, @DeleteColumn, @RenameTable, or @DeleteTable.

Complex data transformations or table splits: Write a manual val MIGRATION_X_Y = object : Migration(X, Y) { ... } in data/local/migration/DatabaseMigrations.kt, register it in .addMigrations(MIGRATION_X_Y) inside DatabaseModule.kt, and add a corresponding MigrationTestHelper test in androidTest/.

5. Fast Modification Guidelines (AI & Developer Playbook)
Standard Modification Recipes
Recipe A: Adding a New Feature Screen

Contract (feature/[name]/[Name]Contract.kt): Define @Immutable data class [Name]UiState, sealed interface [Name]UiEvent, and sealed interface [Name]UiEffect.

ViewModel (feature/[name]/[Name]ViewModel.kt): Create @HiltViewModel class, expose val uiState: StateFlow<[Name]UiState>, and implement fun onEvent(event: [Name]UiEvent).

Screen (feature/[name]/[Name]Screen.kt): Create [Name]Route (collects state & effects) and [Name]Screen (stateless UI + @Preview function).

Navigation (navigation/ScreenRoutes.kt & AppNavHost.kt): Add @Serializable data object/class [Name] to AppRoute and register composable<AppRoute.[Name]> inside AppNavHost.

Recipe B: Adding or Modifying a Database Field

Entity (data/local/entity/*Entity.kt): Add the property with an explicit @ColumnInfo(name = "snake_case_name", defaultValue = "...").

Domain Model (domain/model/*.kt): Add the clean property to the domain data class.

Mapper (data/mapper/*Mapper.kt): Map the new field in both Entity.toDomain() and Domain.toEntity().

Database (data/local/AppDatabase.kt): Increment version by 1 and register the @AutoMigration or manual Migration.

Verify Schema: Run ./gradlew kspDebugKotlin to generate the updated Room schema JSON in app/schemas/ and inspect the diff.

Compose & Kotlin Coding Rules

Modifier Contract: Every reusable Composable must accept modifier: Modifier = Modifier as its first optional parameter and apply it only to its root layout node.

Recomposition Stability:

Annotate all UiState classes and Domain models passed into Composables with @Immutable (or @Stable if they contain reactive state).

Always provide a stable key parameter in lazy layouts: items(items = uiState.tasks, key = { it.id }) { task -> ... }.

State Hoisting: Child components under feature/*/components/ must be stateless. Pass primitive values or domain models down, and pass event lambdas up.

Coroutines & Threading:

Never use GlobalScope.

Inject coroutine dispatchers (@IoDispatcher, @DefaultDispatcher) into repositories and use cases rather than hardcoding Dispatchers.IO, ensuring deterministic unit tests with StandardTestDispatcher.

Common Pitfall & Anti-Pattern Matrix
Anti-Pattern (NEVER DO THIS)	Production Pattern (ALWAYS DO THIS)	Why It Matters
Using collectAsState() in Compose	Use collectAsStateWithLifecycle()	Stops active Room/Flow collection when the app goes into the background, saving battery and CPU
Exposing MutableStateFlow or Channel publicly from ViewModel	Expose read-only StateFlow (asStateFlow()) and Flow (receiveAsFlow())	Prevents UI layer from mutating state outside the unidirectional onEvent contract
Triggering data fetches inside init {} via one-shot launch { loadData() }	Build a declarative StateFlow pipeline using combine(...).stateIn(...)	Automatically survives configuration changes, process death restoration, and DB updates
Multiple boolean modal flags (showDeleteDialog, showEditSheet)	Single activeModal: FeatureModalState sealed interface in UiState	Prevents impossible UI states where two modals or bottom sheets attempt to render simultaneously
Passing NavController or ViewModel into child UI components	Pass UiState and (UiEvent) → Unit or navigation lambdas	Keeps @Preview working, avoids tight coupling, and prevents recomposition cascades
Putting string routes like "task_detail/$id" in navigation calls	Use @Serializable data class TaskDetail(val taskId: String)	Eliminates runtime crash risks from malformed URL strings or missing bundle arguments
Returning List<Entity> from DAO and manually refreshing after writes	Return Flow<List<Entity>> from DAO	Guarantees the UI automatically updates the instant any SQLite write completes
Build, Test & Verification Command Cheat Sheet

Run these commands from the project root directory to validate changes before completing any task:

Bash
# 1. Fast compilation & KSP code generation check (verifies Room schemas, Hilt DI graph, and Serialization)
./gradlew compileDebugKotlin

# 2. Assemble Debug APK
./gradlew assembleDebug

# 3. Run all local JVM Unit Tests (ViewModels, UseCases, Mappers, Repositories)
./gradlew testDebugUnitTest

# 4. Run a single targeted Unit Test class
./gradlew testDebugUnitTest --tests "com.app.project.feature.tasks.TasksViewModelTest"

# 5. Run Android Lint & static analysis checks
./gradlew lintDebug

# 6. Run instrumented Room Migration & Compose UI tests (requires connected device/emulator)
./gradlew connectedDebugAndroidTest

# 7. Install Debug build and launch MainActivity via ADB
./gradlew installDebug && adb shell am start -n com.app.project/.MainActivity

# 8. Stream filtered crash and application logs from connected device
adb logcat -v color --pid=$(adb shell pidof -s com.app.project)
