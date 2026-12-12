package com.maisonmk.emmanuel;

/**
 * The text of the Privacy Policy and the Terms of Service.
 *
 * Each entry is one block. The first two characters say what it is:
 *   "H:" heading   "P:" paragraph   "B:" bullet point
 * To change the wording, edit the arrays below and bump LAST_UPDATED.
 */
public final class LegalContent {

    private LegalContent() {
    }

    public static final String LAST_UPDATED = "December 11, 2026";

    public static final String[] PRIVACY = {
            "P:This policy explains what Maison MK (\"we\", \"the app\") collects when you use the app, "
                    + "why, and what you can do about it. We keep it short and plain on purpose.",

            "H:1. What we collect",
            "P:Information you give us:",
            "B:Account: your full name, email address and password. Your password is stored only as a "
                    + "one-way hash; nobody, including the developers, can read it.",
            "B:Profile (all optional): phone number, city, profession, short bio and profile picture.",
            "B:Chat: the username you choose, and the text and voice messages you send.",
            "B:Video lessons: your likes and the comments you write.",
            "B:Courses (admin accounts only): the titles, descriptions, pictures, videos, PDF "
                    + "documents and contact details the admin publishes.",
            "P:Information created by using the app:",
            "B:A login token. It is kept on your phone and, as a hash, on our server. It expires after "
                    + "90 days or when you log out.",
            "B:Message times and whether a message was read (this is how \"Seen\" works).",
            "B:Your course progress. It is stored only on your phone, never sent to our server.",
            "B:PDF documents you open. A copy is kept in the app's temporary storage on your phone so "
                    + "it opens faster next time. \"Clear saved course list and downloaded PDFs\" in "
                    + "Settings removes them.",
            "P:Information we do not collect: your location, contacts, call history, advertising ID or "
                    + "payment details. The app has no ads and no analytics or tracking tools.",

            "H:2. Why we use it",
            "B:To create your account, log you in and reset a forgotten password (we email you a "
                    + "6-digit code that expires in 15 minutes).",
            "B:To show your name and picture next to your comments and in chats.",
            "B:To deliver your messages to the person you send them to.",
            "B:To keep the app safe (for example, limits on how fast messages can be sent) and to fix bugs.",
            "P:We do not sell your information and we do not use it for advertising.",

            "H:3. Who can see it",
            "B:Everyone who uses the app can see your name, your role (student or admin) and, if you "
                    + "set one, your profile picture next to your video comments.",
            "B:Someone who knows your chat username can find you. They see only your name, username "
                    + "and picture, never your email or phone number.",
            "B:A chat message is visible only to you and the person you sent it to. Voice files cannot "
                    + "be opened by web address; only the sender and the receiver can play them.",
            "B:The app's administrator and the developers can access stored account data, but only "
                    + "when needed to run the service, fix a problem or follow the law. We do not read "
                    + "private chats except to investigate a report of abuse.",
            "P:We share information with others only if the law requires it, or to protect someone's "
                    + "safety.",

            "H:4. Where it is stored and how it is protected",
            "P:Data is stored on our server, which is hosted by alwaysdata. The app talks to the "
                    + "server over an encrypted (HTTPS) connection. No system is perfectly secure, but "
                    + "we use hashed passwords, hashed login tokens and access checks on every request.",

            "H:5. Permissions",
            "B:Internet: to talk to the server.",
            "B:Microphone: only when you record a voice message. Android asks you first, and you can "
                    + "turn it off in your phone's settings at any time.",
            "B:Photos and files: only the pictures or videos you choose yourself through the phone's "
                    + "picker.",

            "H:6. Bug reports",
            "P:\"Report a bug\" opens your own email app with a message to the developers. It includes "
                    + "the summary and details you typed, the screenshots you attach, your Android "
                    + "version and your phone model. Nothing is sent until you press Send in your email "
                    + "app. Please do not include passwords or private information in screenshots.",

            "H:7. How long we keep it",
            "P:We keep your account and content while your account exists. Chat messages you delete "
                    + "are removed for both people. When an account is deleted, its profile, messages, "
                    + "comments and likes are deleted with it.",

            "H:8. Your choices",
            "B:Edit your name, phone, city, profession, bio and picture in Settings > Edit profile.",
            "B:Change your chat username from the chat list.",
            "B:Delete your own messages and comments.",
            "B:Log out in Settings, which also removes your login and cached picture from the phone.",
            "B:Ask for a copy of your data, a correction, or deletion of your account by emailing the "
                    + "developers (see section 11). We will answer within a reasonable time.",

            "H:9. Children",
            "P:Maison MK is meant for adults and young people old enough to use an email account "
                    + "responsibly. If you are under 16, use the app with the permission of a parent or "
                    + "guardian. If you believe a child has given us information without permission, "
                    + "contact us and we will delete it.",

            "H:10. Changes to this policy",
            "P:If we change this policy, the new version appears in the app with a new \"last updated\" "
                    + "date. Using the app after a change means you accept it.",

            "H:11. Contact",
            "P:Questions or requests about your data:",
            "B:" + "emmapazweri@gmail.com",
            "B:" + "tresormayuto1962@gmail.com"
    };

    public static final String[] TERMS = {
            "P:These terms are the agreement between you and Maison MK. By creating an account or "
                    + "using the app you agree to them. If you do not agree, please do not use the app.",

            "H:1. The service",
            "P:Maison MK is a learning app for public secretary skills. It offers course information, "
                    + "video lessons with likes and comments, and private chat between users. Features "
                    + "may change, and some may be added or removed without notice.",

            "H:2. Your account",
            "B:Give accurate information and keep your password private. You are responsible for "
                    + "what happens under your account.",
            "B:One person, one account. Do not pretend to be someone else.",
            "B:Tell us quickly if you think someone else is using your account.",
            "B:Chat usernames must be 3 to 20 characters. Names reserved for the administration "
                    + "(such as admin, support or maisonmk) cannot be taken.",

            "H:3. Acceptable use",
            "P:When you comment, chat or send voice messages, you must not:",
            "B:harass, threaten, insult or discriminate against anyone;",
            "B:share sexual, violent or hateful content, or anything illegal;",
            "B:spam, advertise, scam or ask other users for money or passwords;",
            "B:share other people's private information without their permission;",
            "B:upload malware or try to break, overload or get around the app or the server;",
            "B:copy, record or republish course material or videos outside the app without permission.",

            "H:4. Your content",
            "P:You own what you write and record. You give Maison MK permission to store it and show it "
                    + "to the people you send it to or, for comments, to other users, only so the app "
                    + "can work. You promise you have the right to share it.",

            "H:5. Course material",
            "P:Courses, videos, pictures, PDF documents and texts published in the app belong to Maison MK or the "
                    + "people who made them. You may watch and use them for your own learning, not "
                    + "resell or redistribute them.",

            "H:6. Moderation",
            "P:We may remove content, restrict features or suspend or delete an account that breaks "
                    + "these terms or puts others at risk. The administrator can delete any comment. "
                    + "To report abuse, use \"Report a bug\" or email the developers.",

            "H:7. Learning and results",
            "P:The courses are for general learning. We do not promise a particular grade, job or "
                    + "result. Course contact details (phone, WhatsApp, email, website) belong to the "
                    + "course providers; any arrangement you make with them is between you and them.",

            "H:8. Availability",
            "P:We try to keep the app running, but it is provided \"as is\" and \"as available\". It "
                    + "needs an internet connection and may be unavailable for maintenance or because "
                    + "of problems we do not control. Voice messages and videos use mobile data.",

            "H:9. Limit of liability",
            "P:To the extent the law allows, Maison MK and its developers are not responsible for "
                    + "indirect or consequential losses, for lost messages or data, or for what other "
                    + "users say or do. Nothing in these terms limits rights you have under the law "
                    + "that cannot be limited.",

            "H:10. Ending your account",
            "P:You can stop using the app at any time and ask the developers to delete your account. "
                    + "We can end or suspend access if you break these terms. Sections that by their "
                    + "nature should continue (such as content ownership and liability) continue after "
                    + "that.",

            "H:11. Changes",
            "P:We may update these terms. The new version appears in the app with a new \"last updated\" "
                    + "date, and using the app afterward means you accept it.",

            "H:12. Privacy",
            "P:How we handle your personal information is described in the Privacy Policy, which is "
                    + "part of these terms.",

            "H:13. Contact",
            "B:" + "emmapazweri@gmail.com",
            "B:" + "tresormayuto1962@gmail.com"
    };
}
