package com.example.bookdate.ui.listener

import com.example.bookdate.data.local.MatchedUser

interface OnMatchListener {
    fun onClick(match: MatchedUser)
}