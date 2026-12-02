
import React from 'react'
import { Star, Clock } from 'lucide-react'

function MovieCard({ movie, movieId, onBook }) {
  if (!movie) return null

  const id = movieId ?? movie.id

  // Movie details received from Spring Boot
  const title = movie.title || movie.name || 'Untitled Movie'
  const posterUrl =
    movie.posterURL?.trim() ||
    movie.posterUrl?.trim() ||
    movie.posterurl?.trim() ||
    `https://picsum.photos/seed/${id}/400/600`

  const genre = movie.genre
  const rating = movie.rating
  const duration = movie.duration

  const language = Array.isArray(movie.languages)
    ? movie.languages.join(', ')
    : movie.language || movie.languages || ''

  const handleBook = (e) => {
    e.stopPropagation()

    if (onBook && id != null) {
      onBook(id)
    }
  }

  return (
    <div
      className="card card-hover p-3 overflow-hidden group cursor-pointer flex flex-col h-full bg-white/5 border border-white/10 backdrop-blur-md hover:border-pink-500/30 rounded-[28px]"
      onClick={handleBook}
    >
      {/* Poster */}
      <div className="relative aspect-[2/3] w-full overflow-hidden bg-slate-900 rounded-2xl">
        <img
          src={posterUrl}
          alt={title}
          loading="lazy"
          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500 ease-out"
          onError={(e) => {
            e.currentTarget.onerror = null
            e.currentTarget.src =
              `https://picsum.photos/seed/${id}/400/600`
          }}
        />

        {/* Rating Badge */}
        {rating != null && (
          <div className="absolute bottom-2 left-2 bg-[#0c082b]/80 backdrop-blur-md text-white px-2 py-1 rounded-xl text-[10px] font-bold flex items-center gap-1 shadow-md border border-white/5">
            <Star className="w-3 h-3 fill-pink-500 text-pink-500" />
            <span>{rating}</span>
          </div>
        )}

        {/* Certification Badge */}
        {movie.certification && (
          <div className="absolute top-2 right-2 bg-pink-500/80 backdrop-blur-md text-white px-2 py-0.5 rounded-lg text-[9px] font-extrabold tracking-wider shadow-sm uppercase border border-white/10">
            {movie.certification}
          </div>
        )}
      </div>

      {/* Details */}
      <div className="p-3 flex-1 flex flex-col justify-between pt-4">
        <div>
          <h3
            className="font-extrabold text-sm leading-tight text-white group-hover:text-pink-400 transition-colors duration-200 line-clamp-1 mb-1"
            title={title}
          >
            {title}
          </h3>

          {genre && (
            <p className="text-[11px] font-medium text-slate-400 truncate mb-3">
              {genre}
            </p>
          )}
        </div>

        <div className="flex items-center justify-between mt-auto pt-2 border-t border-white/5">
          {language && (
            <span className="text-[9px] uppercase font-bold text-cyan-400 bg-cyan-400/10 border border-cyan-400/20 px-2 py-0.5 rounded-md">
              {language}
            </span>
          )}

          {duration != null && (
            <span className="text-[10px] font-medium text-slate-400 flex items-center gap-1">
              <Clock className="w-3 h-3 text-slate-500" />
              {duration}m
            </span>
          )}
        </div>
      </div>
    </div>
  )
}

export default MovieCard
