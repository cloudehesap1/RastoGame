package com.rasto.profile

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rasto.core.designsystem.PlayerAvatar
import com.rasto.core.designsystem.RastoButton
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.model.Gender
import com.rasto.core.model.ProfileRules
import com.rasto.networking.NakamaException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class OnboardingViewModel(private val repo: ProfileRepository) : ViewModel() {
    var step by mutableStateOf(0)
    var username by mutableStateOf("")
    var usernameServerError by mutableStateOf<String?>(null)
    var gender by mutableStateOf<Gender?>(null)
    var birthDate by mutableStateOf<LocalDate?>(null)
    var photo by mutableStateOf<ByteArray?>(null)
    var photoProcessing by mutableStateOf(false)
    var acceptedTerms by mutableStateOf(false)
    var submitting by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    val country: String = Locale.getDefault().country.takeIf { it.length == 2 } ?: "TR"

    val usernameLocalError get() = if (username.isEmpty()) null else ProfileRules.validateUsername(username)?.text()
    val ageOk get() = birthDate?.let { ProfileRules.isOldEnough(it, LocalDate.now()) } == true

    fun canContinue(): Boolean = when (step) {
        0 -> username.isNotBlank() && usernameLocalError == null
        1 -> gender != null
        2 -> ageOk
        3 -> !photoProcessing
        4 -> acceptedTerms && !submitting
        else -> false
    }

    fun submit(onDone: () -> Unit) {
        val g = gender ?: return
        val b = birthDate ?: return
        submitting = true
        error = null
        viewModelScope.launch {
            try {
                repo.completeProfile(username, g, b, country)
                photo?.let { bytes ->
                    // Profil oluştu; fotoğraf yüklenemezse kullanıcı sonra profilden tekrar deneyebilir.
                    runCatching { repo.setAvatar(bytes) }
                }
                onDone()
            } catch (e: Exception) {
                if (e is NakamaException && e.kind == NakamaException.Kind.CONFLICT) {
                    usernameServerError = e.userMessage()
                    step = 0
                } else {
                    error = e.userMessage()
                }
            } finally {
                submitting = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    repo: ProfileRepository,
    onFinished: () -> Unit,
    onSignOut: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val vm: OnboardingViewModel = viewModel { OnboardingViewModel(repo) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val totalSteps = 5
    val progress by animateFloatAsState((vm.step + 1f) / totalSteps, label = "progress")

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            vm.photoProcessing = true
            scope.launch {
                vm.photo = runCatching { ImageCompressor.toAvatarJpeg(context, uri) }
                    .onFailure { vm.error = "Fotoğraf işlenemedi" }
                    .getOrNull()
                vm.photoProcessing = false
            }
        }
    }

    BackHandler(enabled = vm.step > 0) { vm.step-- }

    Column(
        Modifier.fillMaxSize().background(RastoColors.Background)
            .statusBarsPadding().navigationBarsPadding().imePadding().padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (vm.step > 0) vm.step-- else onSignOut() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = RastoColors.Primary,
                trackColor = RastoColors.SurfaceHigh,
            )
            Text("  ${vm.step + 1}/$totalSteps", style = MaterialTheme.typography.labelLarge, color = RastoColors.TextSecondary)
        }
        Spacer(Modifier.height(24.dp))

        AnimatedContent(
            targetState = vm.step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir / 3 } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "step",
        ) { step ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> UsernameStep(vm)
                    1 -> GenderStep(vm)
                    2 -> BirthDateStep(vm)
                    3 -> PhotoStep(vm) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    else -> TermsStep(vm, onOpenTerms, onOpenPrivacy)
                }
            }
        }

        vm.error?.let {
            Text(it, color = RastoColors.Error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 10.dp))
        }
        RastoButton(
            text = when (vm.step) {
                3 -> if (vm.photo == null) "Şimdilik atla" else "Devam"
                4 -> "Profili oluştur"
                else -> "Devam"
            },
            enabled = vm.canContinue(),
            loading = vm.submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                vm.error = null
                if (vm.step < 4) vm.step++ else vm.submit(onFinished)
            },
        )
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(6.dp))
    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary)
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun UsernameStep(vm: OnboardingViewModel) {
    StepHeader("Kullanıcı adın", "Diğer oyuncular seni bu adla görecek. Sonradan değiştirebilirsin.")
    val err = vm.usernameServerError ?: vm.usernameLocalError
    OutlinedTextField(
        value = vm.username,
        onValueChange = {
            vm.username = it.take(ProfileRules.USERNAME_MAX).replace(" ", "")
            vm.usernameServerError = null
        },
        singleLine = true,
        label = { Text("Kullanıcı adı") },
        prefix = { Text("@") },
        isError = err != null,
        supportingText = { Text(err ?: "3–20 karakter: harf, rakam, _ ve .") },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun GenderStep(vm: OnboardingViewModel) {
    StepHeader("Cinsiyetin", "Eşleştirme tercihlerinde kullanılır. Profilinde gösterilip gösterilmeyeceğini ayarlardan seçebilirsin.")
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        GenderCard("Erkek", Icons.Filled.Male, RastoColors.Accent, vm.gender == Gender.MALE, Modifier.weight(1f)) { vm.gender = Gender.MALE }
        GenderCard("Kadın", Icons.Filled.Female, RastoColors.Hot, vm.gender == Gender.FEMALE, Modifier.weight(1f)) { vm.gender = Gender.FEMALE }
    }
}

@Composable
private fun GenderCard(label: String, icon: ImageVector, tint: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(150.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) tint.copy(alpha = 0.16f) else RastoColors.Surface)
            .border(2.dp, if (selected) tint else RastoColors.Outline, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateStep(vm: OnboardingViewModel) {
    StepHeader(
        "Doğum tarihin",
        "Rasto'da yabancılarla sesli ve yazılı sohbet olduğu için en az ${ProfileRules.MIN_AGE} yaşında olmalısın. " +
            "Doğum tarihin başkalarına gösterilmez.",
    )
    var open by remember { mutableStateOf(false) }
    val fmt = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr")) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(RastoColors.Surface)
            .border(1.dp, RastoColors.Outline, RoundedCornerShape(16.dp))
            .clickable { open = true }.padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.CalendarMonth, null, tint = RastoColors.Accent)
        Spacer(Modifier.size(12.dp))
        Text(vm.birthDate?.format(fmt) ?: "Tarih seç", style = MaterialTheme.typography.titleMedium)
    }
    val b = vm.birthDate
    if (b != null && !vm.ageOk) {
        Spacer(Modifier.height(12.dp))
        Text(
            "Rasto'yu kullanmak için en az ${ProfileRules.MIN_AGE} yaşında olmalısın.",
            color = RastoColors.Error, style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (open) {
        val thisYear = LocalDate.now().year
        val state = rememberDatePickerState(
            initialSelectedDateMillis = vm.birthDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            initialDisplayedMonthMillis = LocalDate.of(thisYear - 20, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = (thisYear - 100)..thisYear,
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        vm.birthDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    open = false
                }) { Text("Tamam") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Vazgeç") } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun PhotoStep(vm: OnboardingViewModel, onPick: () -> Unit) {
    StepHeader("Profil fotoğrafı", "Oyuncular seni fotoğrafınla tanır. İstersen sonra da ekleyebilirsin.")
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.clickable(onClick = onPick)) {
            PlayerAvatar(model = vm.photo, size = 150.dp, ring = true)
            Box(
                Modifier.align(Alignment.BottomEnd).size(44.dp).clip(RoundedCornerShape(50))
                    .background(RastoColors.BrandGradient),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.AddAPhoto, "Fotoğraf seç", tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
    }
    Spacer(Modifier.height(16.dp))
    if (vm.photoProcessing) {
        Text("Fotoğraf hazırlanıyor…", color = RastoColors.TextSecondary, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TermsStep(vm: OnboardingViewModel, onOpenTerms: () -> Unit, onOpenPrivacy: () -> Unit) {
    StepHeader("Son adım", "Güvenli bir topluluk için kurallarımızı oku ve onayla.")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = vm.acceptedTerms,
            onCheckedChange = { vm.acceptedTerms = it },
            colors = CheckboxDefaults.colors(checkedColor = RastoColors.Primary),
        )
        Column {
            Text("Kullanım Koşulları'nı ve Gizlilik Politikası'nı okudum, kabul ediyorum.", style = MaterialTheme.typography.bodyMedium)
            Row {
                Text("Kullanım Koşulları", color = RastoColors.Accent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable(onClick = onOpenTerms).padding(vertical = 6.dp))
                Text("   ·   ", color = RastoColors.TextSecondary)
                Text("Gizlilik Politikası", color = RastoColors.Accent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable(onClick = onOpenPrivacy).padding(vertical = 6.dp))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(
        "• Taciz, hakaret ve uygunsuz içerik yasaktır.\n• Rahatsız olduğun oyuncuyu engelleyebilir ve şikâyet edebilirsin.\n" +
            "• Mikrofonun sen açmadıkça kapalı kalır.",
        style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary,
    )
}
