# Firoza Tracker — Supabase মাল্টি-ডিভাইস ও রোল-ভিত্তিক সেটআপ নির্দেশিকা

## ১. সুপাবেজ প্রজেক্ট ও ডাটাবেজ মাইগ্রেশন
১. [Supabase Dashboard](https://supabase.com/dashboard)-এ একটি নতুন প্রজেক্ট তৈরি করুন।
২. **SQL Editor** খুলে নিচের দুইটি ফাইল ক্রমানুসারে Run করুন (অথবা Supabase CLI দিয়ে `supabase db push` চালান):
   - `supabase/migrations/202612030001_initial_schema.sql`
   - `supabase/migrations/202612030002_rls_and_role_policies.sql`
৩. **Authentication -> Providers -> Email** চালু রাখুন (টেস্টিংয়ের জন্য প্রয়োজনে Confirm Email বন্ধ রাখতে পারেন)।

## ২. অ্যাপে API Key ও URL যুক্ত করা
Google AI Studio-র **Secrets** প্যানেলে নিচের দুটি সিক্রেট যোগ করুন:
- `SUPABASE_URL`: আপনার Supabase Project Settings -> API -> Project URL
- `SUPABASE_ANON_KEY`: আপনার Supabase Project Settings -> API -> `anon` / `publishable` key

## ৩. মাল্টি-ডিভাইস ও এডমিন/ইউজার ব্যবহারবিধি
- **প্রথম ডিভাইস (Admin / Owner):** অ্যাপের **ক্লাউড সিংক ও রোল** স্ক্রিনে ইমেইল ও পাসওয়ার্ড দিয়ে একাউন্ট খুলুন ও **"নতুন দোকান (Workspace) তৈরি করুন"** চাপুন। সাথে সাথে একটি ৬-অক্ষরের **Shop Join Code** তৈরি হবে।
- **অন্যান্য ডিভাইস (Manager / Staff / Retailer):** ওই ডিভাইসে নিজের ইমেইল দিয়ে Sign In করে অ্যাডমিনের দেওয়া **Shop Join Code** দিয়ে জয়েন করুন।
- **ইউজার রোল ও এক্সেস নিয়ন্ত্রণ:** অ্যাডমিন ড্যাশবোর্ড থেকে প্রতিটি ইউজারের রোল (`OWNER`, `MANAGER`, `STAFF`, `RETAILER`), শাখা, ব্র্যান্ড এবং আলাদা আলাদা পারমিশন রিয়েল-টাইমে নিয়ন্ত্রণ করতে পারবেন।
