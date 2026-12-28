package com.example.mobile_supermarket

import com.example.mobile_supermarket.domain.Account
import com.example.mobile_supermarket.domain.ProfileInfo

internal val testBuyer = Account(1, "buyer", false, ProfileInfo("Buyer", "", ""))
internal val testAdmin = Account(2, "admin", true, ProfileInfo("Admin", "", ""))
