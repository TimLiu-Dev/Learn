"""Sentences for the training data. {when} = "tomorrow at 7", {for} = "7 tomorrow", without a leading "at"."""

TEMPLATES = {
    "ALARM": [
        "wake me up {when}", "wake me {when}", "set an alarm for {for}", "alarm {when}", "I need an alarm {when}",
        "set my alarm for {for}", "can you wake me {when}", "please set an alarm {when}", "I want to get up {when}",
        "get me out of bed {when}", "new alarm, {for}", "make an alarm for {for}", "I have to be awake {when}",
        "ring {when}", "don't let me sleep longer than {for}", "could you set the alarm to {for}",
        "I have an early meeting, wake me {when}", "add an alarm {when} please", "let the phone ring {when}",
        "alarm clock {for}",
    ],
    "TIMER": [
        "set a timer for {minutes}", "timer {minutes}", "{minutes} timer please", "start a timer for {minutes}",
        "count down {minutes}", "give me {minutes} on the clock", "the pasta needs {minutes}, start the timer",
        "start a countdown of {minutes}", "I need a timer, {minutes}", "can you time {minutes} for me",
        "please run a timer of {minutes}", "new timer: {minutes}", "tell me when {minutes} are over",
        "the pizza is in the oven, set {minutes}", "begin {minutes} countdown", "put {minutes} on the timer",
    ],
    "REMIND": [
        "remind me to {task} {when}", "remind me {when} to {task}", "{when} remind me to {task}",
        "set a reminder to {task} {when}", "don't let me forget to {task} {when}", "I must {task} {when}, remind me",
        "reminder {when}: {task}", "can you remind me to {task} {when}", "please remind me {when} to {task}",
        "add a reminder for {for}: {task}", "I need to {task} {when}, please remind me", "new reminder, {task}, {for}",
        "make sure I {task} {when}", "help me remember to {task} {when}", "send me a reminder {when} to {task}",
        "create a reminder: {task} {when}", "I always forget to {task}, remind me {when}",
        "could you remind me {when} that I have to {task}", "note for {for}: {task}", "put a reminder {when} to {task}",
    ],
    "CALL": [
        "call {name}", "please call {name}", "ring {name} for me", "phone {name}", "I want to talk to {name}",
        "can you call {name} now", "start a call with {name}", "dial {name}", "get {name} on the phone",
        "make a call to {name}", "give {name} a call", "connect me with {name}",
    ],
    # Every sentence is its own template here. The app cannot do these things.
    "NONE": [
        "play some music", "what is the weather tomorrow", "turn off the lights", "what time is it", "cancel my alarm",
        "delete the timer", "how tall is the Eiffel Tower", "tell me a joke", "open the camera", "take a photo",
        "send an email to Anna", "translate good morning to French", "stop the alarm", "how many alarms do I have",
        "when does the shop close", "book a table for two at 7", "what is on my calendar on Monday", "turn the volume up",
        "thank you", "good morning", "who won the match yesterday", "navigate to the station", "is it going to rain on Friday",
        "remove all my reminders", "how long is my timer still running", "find a recipe for pancakes", "order a pizza for 8",
        "did Maria call me", "read my messages", "switch on the heating", "what is 15 percent of 80", "pause the timer",
        "show me my reminders", "write a message to Tom", "how do I set an alarm", "why did my alarm not ring",
        "start the car", "what day is it today", "buy two tickets for Saturday at 8", "never mind",
    ],
}

NAMES = ["Anna", "Tom", "Maria", "Mr. Schmidt", "my mother", "Dad", "Sofia", "the dentist", "Lukas", "my sister", "Dr. Novak",
         "Emma", "Paul", "the office", "Aisha", "Minh", "grandma", "Oliver", "my boss", "Yuki"]

TASKS = ["buy milk", "water the plants", "take my pills", "feed the cat", "pay the rent", "call the bank", "pick up the kids",
         "send the report", "take out the trash", "charge the car", "book the flight", "wash the car", "email the landlord",
         "return the library books", "clean the kitchen", "walk the dog", "check the oven", "renew my passport",
         "buy a birthday present", "back up my laptop", "turn off the heating", "order new filters", "close the windows",
         "prepare the slides", "do my stretching exercises", "bring the documents", "pay the electricity bill",
         "pick up the parcel", "write to Emma", "buy bread and eggs", "print the tickets", "change the bed sheets",
         "text my brother", "cancel the subscription", "lock the bikes", "take the cake out of the freezer",
         "read the contract", "move the car", "iron a shirt", "submit the tax form"]
