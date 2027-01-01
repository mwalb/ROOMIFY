package org.com.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import org.com.i18n.LocalRoomifyStrings
import org.com.ui.AppColors
import org.com.ui.components.RoomifyLogo

@Composable
fun RoleSelectionScreen(
    selectedRole: String,
    onRoleSelected: (String) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalRoomifyStrings.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AppColors.SplashGradientStart,
                        AppColors.SplashGradientEnd
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            RoomifyLogo(
                size = 76.dp,
                showBadge = true,
                badgeShape = CircleShape
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = strings.welcomeToRoomify,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            Text(
                text = strings.chooseHowToContinue,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 16.sp
            )

            Spacer(
                modifier = Modifier.height(32.dp)
            )

            RoleButton(
                title = strings.tenantRole,
                selected = selectedRole == "tenant",
                onClick = {
                    onRoleSelected("tenant")
                }
            )

            Spacer(
                modifier = Modifier.height(14.dp)
            )

            RoleButton(
                title = strings.propertyOwner,
                selected = selectedRole == "owner",
                onClick = {
                    onRoleSelected("owner")
                }
            )

            Spacer(
                modifier = Modifier.height(24.dp)
            )

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.15f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.back)
            }
        }
    }
}


@Composable
private fun RoleButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {

    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor =
                if (selected) {
                    Color.White
                } else {
                    Color.White.copy(alpha = 0.15f)
                },
            contentColor =
                if (selected) {
                    AppColors.SplashGradientStart
                } else {
                    Color.White
                }
        )
    ) {

        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}