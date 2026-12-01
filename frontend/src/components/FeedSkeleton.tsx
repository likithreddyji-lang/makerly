export function FeedSkeleton() {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 gap-5" aria-hidden="true">
      {[0, 1, 2, 3].map((idx) => (
        <div key={idx} className="rounded-2xl bg-white border border-[#E7DDD1] overflow-hidden animate-pulse">
          <div className="px-4 py-3 flex items-center gap-2">
            <div className="h-8 w-8 rounded-full bg-[#E7DDD1]" />
            <div className="h-3.5 w-32 rounded bg-[#E7DDD1]" />
          </div>
          <div className="aspect-4/3 bg-[#F1EAE0]" />
          <div className="p-4 space-y-3">
            <div className="flex justify-between gap-2">
              <div className="h-4 w-40 rounded bg-[#E7DDD1]" />
              <div className="h-4 w-14 rounded bg-[#E7DDD1]" />
            </div>
            <div className="h-10 w-full rounded-xl bg-[#F1EAE0]" />
          </div>
        </div>
      ))}
    </div>
  );
}
