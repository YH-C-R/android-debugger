package com.android.debugger.ui.features

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.debugger.R
import com.android.debugger.ui.theme.DebuggerTheme

@Composable
fun OnboardingPage(textInterval: Dp, appVersion: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(textInterval),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.onboarding_slogan),
            style = MaterialTheme.typography.headlineSmall
        )

        // The flexible spacer that uses the value calculated above.
        Spacer(modifier = Modifier.height(textInterval))

        Text(
            text = "v.$appVersion",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    DebuggerTheme {
        OnboardingPage(textInterval = 16.dp, appVersion = "1.0-preview")
    }
}